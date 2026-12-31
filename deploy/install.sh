#!/usr/bin/env bash
# =====================================================================
# DopaSteam 云服务器一键部署脚本（适配 2 vCPU / 2 GiB / 40 GiB 小内存服务器）
# 适用系统：Ubuntu / Debian (apt) 、CentOS / Alibaba Cloud Linux (dnf 或 yum)
#
# 用法：
#   1) 把 dopasteam-deploy.tar.gz 和 asset.tar.gz 上传到服务器同一目录（如 /root/dopa）
#   2) cd /root/dopa && tar -xzf dopasteam-deploy.tar.gz
#   3) sudo bash install.sh
#      如需强制重新导入游戏数据可加参数： sudo bash install.sh --reimport
# =====================================================================
set -euo pipefail

say() { printf "\033[32m[安装]\033[0m %s\n" "$*"; }
warn() { printf "\033[33m[注意]\033[0m %s\n" "$*"; }
die() { printf "\033[31m[错误]\033[0m %s\n" "$*" >&2; exit 1; }

[ "$(id -u)" = "0" ] || die "请用 root 权限运行：sudo bash install.sh"

HERE="$(cd "$(dirname "$0")" && pwd)"
[ -f "$HERE/demo.jar" ] || die "当前目录未找到 demo.jar，请先解压 dopasteam-deploy.tar.gz 后再运行"

# ---------- 1. 包管理器与 Swap ----------
if command -v apt-get >/dev/null 2>&1; then
  PM="apt"
elif command -v dnf >/dev/null 2>&1; then
  PM="dnf"
elif command -v yum >/dev/null 2>&1; then
  PM="yum"
else
  die "未识别包管理器（仅支持 apt / dnf / yum）"
fi
say "包管理器: $PM"

# 内存 < 3G 且无 swap 时自动创建 2G Swap，防止运行中内存峰值 OOM
MEM_TOTAL_MB="$(awk '/MemTotal/{printf "%d", $2/1024}' /proc/meminfo)"
SWAP_TOTAL_MB="$(awk '/SwapTotal/{printf "%d", $2/1024}' /proc/meminfo)"
if [ "$SWAP_TOTAL_MB" -lt 1024 ] && [ ! -f /swapfile ]; then
  say "当前 Swap 仅 ${SWAP_TOTAL_MB}MB，创建 2G Swap 防止 OOM..."
  fallocate -l 2G /swapfile 2>/dev/null || dd if=/dev/zero of=/swapfile bs=1M count=2048 status=none
  chmod 600 /swapfile
  mkswap /swapfile >/dev/null
  swapon /swapfile
  grep -q '^/swapfile ' /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab
  sysctl -w vm.swappiness=10 >/dev/null 2>&1 || true
fi

install_pkg() {
  local pkg="$1"
  if [ "$PM" = "apt" ]; then
    DEBIAN_FRONTEND=noninteractive apt-get install -y "$pkg"
  else
    "$PM" install -y "$pkg"
  fi
}

# ---------- 2. Java 17+ ----------
NEED_JAVA=1
if command -v java >/dev/null 2>&1; then
  JV_RAW="$(java -version 2>&1 || true)"
  JV="$(sed -n 's/[^0-9]*\([0-9]\{1,2\}\).*/\1/p' <<< "$JV_RAW" | head -n 1)"
  if [ "${JV:-0}" -ge 17 ] 2>/dev/null; then NEED_JAVA=0; fi
fi
if [ "$NEED_JAVA" = "1" ]; then
  say "安装 Java 17 运行环境..."
  if [ "$PM" = "apt" ]; then apt-get update -y; fi
  if ! install_pkg openjdk-17-jre-headless; then
    install_pkg java-17-openjdk-headless
  fi
fi
JAVA_BIN="$(readlink -f "$(command -v java)")"
say "Java 路径: $JAVA_BIN"

# ---------- 3. MySQL / MariaDB ----------
start_db_service() {
  for svc in mysql mysqld mariadb; do
    if systemctl list-unit-files "${svc}.service" >/dev/null 2>&1 && systemctl cat "${svc}.service" >/dev/null 2>&1; then
      systemctl enable "$svc" >/dev/null 2>&1 || true
      systemctl start "$svc" || systemctl restart "$svc"
      return 0
    fi
  done
  service mysql start 2>/dev/null || service mysqld start 2>/dev/null || service mariadb start 2>/dev/null
}

if ! command -v mysql >/dev/null 2>&1; then
  say "安装 MySQL 服务端（找不到 mysql-server 时回退 mariadb-server）..."
  if [ "$PM" = "apt" ]; then
    apt-get update -y
    install_pkg mysql-server || install_pkg mariadb-server
  else
    install_pkg mysql-server || install_pkg mariadb-server
  fi
  start_db_service
  sleep 3
fi

# 写入 MySQL 小内存配置（performance_schema 关闭可省约 80MB 内存）
LOWMEM_DIR=""
if [ -d /etc/mysql/mysql.conf.d ]; then LOWMEM_DIR=/etc/mysql/mysql.conf.d;
elif [ -d /etc/mysql/conf.d ]; then LOWMEM_DIR=/etc/mysql/conf.d;
elif [ -d /etc/my.cnf.d ]; then LOWMEM_DIR=/etc/my.cnf.d;
fi
if [ -n "$LOWMEM_DIR" ] && [ -f "$HERE/mysql-lowmem.cnf" ]; then
  cp "$HERE/mysql-lowmem.cnf" "$LOWMEM_DIR/dopa-lowmem.cnf"
  start_db_service
  systemctl restart mysql 2>/dev/null || systemctl restart mysqld 2>/dev/null || systemctl restart mariadb 2>/dev/null || true
  sleep 2
fi

# 连接 root：优先免密 socket，不行则交互式询问一次
ROOT_ARGS=(-uroot)
if ! mysql "${ROOT_ARGS[@]}" -e "SELECT 1" >/dev/null 2>&1; then
  read -r -s -p "请输入服务器 MySQL 的 root 密码: " ROOT_PWD; echo ""
  ROOT_ARGS=(-uroot -p"$ROOT_PWD")
  mysql "${ROOT_ARGS[@]}" -e "SELECT 1" >/dev/null 2>&1 || die "root 密码不正确，无法初始化数据库"
fi

# 创建应用专用数据库账号 dopa（强随机 hex 密码，避免管道 SIGPIPE），不修改你的 root 密码
APP_DB_PASS="$(head -c 24 /dev/urandom | od -An -tx1 | tr -d ' \n')"
mysql "${ROOT_ARGS[@]}" -e "CREATE USER IF NOT EXISTS 'dopa'@'localhost' IDENTIFIED BY '${APP_DB_PASS}'; ALTER USER 'dopa'@'localhost' IDENTIFIED BY '${APP_DB_PASS}'; GRANT ALL PRIVILEGES ON \`java2026\`.* TO 'dopa'@'localhost'; FLUSH PRIVILEGES;"

# ---------- 4. Redis ----------
if ! command -v redis-server >/dev/null 2>&1 && ! command -v redis-cli >/dev/null 2>&1; then
  say "安装 Redis..."
  if [ "$PM" = "apt" ]; then apt-get update -y; install_pkg redis-server; else install_pkg redis; fi
fi
REDIS_SERVICE="redis"
if systemctl cat redis-server.service >/dev/null 2>&1; then REDIS_SERVICE="redis-server"; fi
systemctl enable "$REDIS_SERVICE" >/dev/null 2>&1 || true
systemctl start "$REDIS_SERVICE" || systemctl restart "$REDIS_SERVICE" || true
# 若已有 Redis 开启了密码保护（ping 返回 NOAUTH），交互式询问密码；无密码则直接本机使用（不暴露公网）
REDIS_PASS="${REDIS_PWD_INPUT:-}"
if [ -z "$REDIS_PASS" ] && command -v redis-cli >/dev/null 2>&1; then
  if redis-cli -h 127.0.0.1 -p 6379 ping 2>&1 | grep -q "NOAUTH"; then
    read -r -s -p "检测到现有 Redis 已设置密码，请输入 Redis 密码: " REDIS_PASS; echo ""
  fi
fi

# ---------- 5. 部署应用文件与图片 ----------
say "部署文件到 /opt/dopasteam ..."
mkdir -p /opt/dopasteam
cp "$HERE/demo.jar" /opt/dopasteam/demo.jar
rm -rf /opt/dopasteam/dist.new
cp -r "$HERE/dist" /opt/dopasteam/dist.new
rm -rf /opt/dopasteam/dist
mv /opt/dopasteam/dist.new /opt/dopasteam/dist

# 查找 asset.tar.gz（优先当前目录，其次上级目录）
ASSET_TAR=""
for p in "$HERE/asset.tar.gz" "$(dirname "$HERE")/asset.tar.gz"; do
  if [ -f "$p" ]; then ASSET_TAR="$p"; break; fi
done
if [ -n "$ASSET_TAR" ]; then
  say "解压游戏图片 $ASSET_TAR 到 /opt/dopasteam/asset ..."
  mkdir -p /opt/dopasteam/asset
  tar -xzf "$ASSET_TAR" -C /opt/dopasteam/asset
elif [ -d "$HERE/asset" ]; then
  mkdir -p /opt/dopasteam/asset
  cp -r "$HERE/asset/." /opt/dopasteam/asset/
else
  warn "未找到 asset.tar.gz 图片包！请稍后手动把图片上传到 /opt/dopasteam/asset/"
fi

# ---------- 6. 初始化数据库（已有数据默认不覆盖） ----------
GAME_ROWS=0
if mysql "${ROOT_ARGS[@]}" -N -B java2026 -e "SELECT COUNT(*) FROM game" >/dev/null 2>&1; then
  GAME_ROWS="$(mysql "${ROOT_ARGS[@]}" -N -B java2026 -e "SELECT COUNT(*) FROM game" 2>/dev/null || echo 0)"
fi
if [ "${GAME_ROWS:-0}" -gt 0 ] && [ "${1:-}" != "--reimport" ]; then
  warn "数据库 java2026 已有 ${GAME_ROWS} 款游戏数据，跳过重复导入（如需覆盖请加 --reimport）"
else
  say "导入初始化 SQL（init-db.sql）..."
  mysql "${ROOT_ARGS[@]}" < "$HERE/init-db.sql"
fi

# ---------- 7. 写入后端环境与 systemd 服务 ----------
cat > /opt/dopasteam/dopasteam.env <<EOF
SPRING_PROFILES_ACTIVE=prod
SERVER_PORT=8080
DB_HOST=127.0.0.1
DB_PORT=3306
DB_NAME=java2026
DB_USERNAME=dopa
DB_PASSWORD=${APP_DB_PASS}
REDIS_HOST=127.0.0.1
REDIS_PORT=6379
REDIS_DATABASE=1
REDIS_PASSWORD=${REDIS_PASS}
ASSET_PATH=/opt/dopasteam/asset
APP_ADMIN_USERNAMES=
CORS_ALLOWED_ORIGINS=
EOF
chmod 600 /opt/dopasteam/dopasteam.env

sed "s|/usr/bin/java|${JAVA_BIN}|g" "$HERE/dopasteam.service" > /etc/systemd/system/dopasteam.service
systemctl daemon-reload
systemctl enable dopasteam >/dev/null 2>&1 || true
systemctl restart dopasteam

# ---------- 8. Nginx ----------
if ! command -v nginx >/dev/null 2>&1; then
  say "安装 Nginx..."
  if [ "$PM" = "apt" ]; then apt-get update -y; install_pkg nginx; else install_pkg nginx; fi
fi
systemctl enable nginx >/dev/null 2>&1 || true

if [ -f /etc/nginx/nginx.conf ] && grep -q 'sites-enabled' /etc/nginx/nginx.conf && [ -d /etc/nginx/sites-enabled ]; then
  # Debian / Ubuntu 使用 sites-enabled：只放一处，默认站点移出目录备份（避免 nginx include * 仍加载 .bak 文件）
  rm -f /etc/nginx/conf.d/dopasteam.conf
  cp "$HERE/nginx-dopasteam.conf" /etc/nginx/sites-enabled/dopasteam.conf
  if [ -e /etc/nginx/sites-enabled/default ] || [ -L /etc/nginx/sites-enabled/default ]; then
    rm -f /root/nginx-default.bak
    mv /etc/nginx/sites-enabled/default /root/nginx-default.bak
  fi
elif [ -d /etc/nginx/conf.d ]; then
  rm -f /etc/nginx/sites-enabled/dopasteam.conf 2>/dev/null || true
  cp "$HERE/nginx-dopasteam.conf" /etc/nginx/conf.d/dopasteam.conf
else
  die "未找到 Nginx 配置目录（/etc/nginx/conf.d 或 sites-enabled）"
fi
nginx -t || die "Nginx 配置测试失败，请检查 /etc/nginx 下是否有重复 server 配置"
systemctl restart nginx

# 防火墙放行 HTTP（云控制台安全组仍需手动放行 80）
if command -v firewall-cmd >/dev/null 2>&1 && firewall-cmd --state >/dev/null 2>&1; then
  firewall-cmd --permanent --add-service=http >/dev/null 2>&1 || true
  firewall-cmd --reload >/dev/null 2>&1 || true
fi
if command -v ufw >/dev/null 2>&1 && ufw status | grep -q "Status: active"; then
  ufw allow 80/tcp >/dev/null 2>&1 || true
fi

# ---------- 9. 启动自检 ----------
say "等待后端启动自检..."
READY=0
for i in $(seq 1 30); do
  sleep 1
  if curl -fsS http://127.0.0.1:8080/api/game/home >/dev/null 2>&1; then READY=1; break; fi
done

echo "=============================================================="
if [ "$READY" = "1" ]; then
  say "部署完成！DopaSteam 已在 80 端口对外服务。"
  free -h || true
  PUBIP="$(curl -fsS --max-time 3 https://api.ipify.org 2>/dev/null || true)"
  [ -n "$PUBIP" ] && say "公网访问地址：http://${PUBIP}/"
  echo "  若打不开，请检查云控制台【安全组/防火墙】是否已放行 80 端口（不要放行 8080/3306/6379）。"
else
  warn "后端 30 秒内未响应，请用下面命令查看启动日志："
  echo "  journalctl -u dopasteam -n 80 --no-pager"
fi
echo "常用运维命令："
echo "  systemctl restart dopasteam   # 重启后端"
echo "  journalctl -u dopasteam -f    # 查看后端日志"
echo "  systemctl status dopasteam    # 查看运行状态"
echo "=============================================================="
