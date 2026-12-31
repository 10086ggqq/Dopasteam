/**
 * 生成云服务器部署包：
 *  1. 生成全新数据库初始化脚本 deploy/init-db.sql（含 user 完整建表，避免全新库执行 ALTER 报错）
 *  2. 汇总 demo.jar（target/）、前端 dist/、deploy/ 配置到 deploy/out/ 并打包为 deploy/out/dopasteam-deploy.zip
 *
 * 运行：先 cd Frontend && npm run build 与根目录 mvn -Dmaven.test.skip=true package，然后 node deploy/build-package.mjs
 */
import fs from 'node:fs'
import path from 'node:path'
import { execFileSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const TAR = process.platform === 'win32' ? 'tar.exe' : 'tar'
const sqlDir = path.join(root, 'src/main/resources/sql')
const schema = fs.readFileSync(path.join(sqlDir, 'schema.sql'), 'utf8')
const data = fs.readFileSync(path.join(sqlDir, 'data.sql'), 'utf8')

const s0 = schema.indexOf('CREATE TABLE IF NOT EXISTS `game`')
const s1 = schema.indexOf('-- 用户注册限制：')
if (s0 < 0 || s1 < 0) throw new Error('schema.sql 中未找到游戏建表片段，请检查结构')
const gameTables = schema.slice(s0, s1)
const trigStart = schema.indexOf('DROP TRIGGER IF EXISTS')
const trig = schema.slice(trigStart)

const userTable = `CREATE TABLE IF NOT EXISTS \`user\` (
  \`id\` BIGINT NOT NULL AUTO_INCREMENT,
  \`username\` VARCHAR(50) NULL,
  \`password\` VARCHAR(100) NULL,
  \`name\` VARCHAR(30) NULL,
  \`age\` INT NULL,
  \`email\` VARCHAR(50) NULL,
  \`balance\` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '钱包余额（元）',
  \`register_ip\` VARCHAR(64) NULL,
  \`register_device\` VARCHAR(64) NULL,
  \`create_time\` DATETIME NULL,
  \`update_time\` DATETIME NULL,
  PRIMARY KEY (\`id\`),
  UNIQUE KEY \`uk_username\` (\`username\`),
  KEY \`idx_user_reg_ip_time\` (\`register_ip\`, \`create_time\`),
  KEY \`idx_user_reg_dev_time\` (\`register_device\`, \`create_time\`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

`

const initSql = '-- DopaSteam 全新服务器完整数据库初始化脚本\nCREATE DATABASE IF NOT EXISTS `java2026` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;\nUSE `java2026`;\n\n'
  + userTable + gameTables + '\n' + trig + '\n\n' + data + '\n'
fs.writeFileSync(path.join(root, 'deploy/init-db.sql'), initSql, 'utf8')
console.log('已生成 deploy/init-db.sql（', Math.round(initSql.length / 1024), 'KB）')

const deployDir = path.join(root, 'deploy')
const outDir = path.join(deployDir, 'out')
const pkgDir = path.join(outDir, 'pkg')
fs.rmSync(pkgDir, { recursive: true, force: true })
fs.mkdirSync(pkgDir, { recursive: true })

// 1. 后端 jar
const targetDir = path.join(root, 'target')
const jar = fs.readdirSync(targetDir).find((f) => f.startsWith('demo-') && f.endsWith('.jar') && !f.endsWith('.original'))
if (!jar) throw new Error('target 下未找到 jar 包，请先执行 mvn clean package')
const jarBuf = fs.readFileSync(path.join(targetDir, jar))
for (const forbidden of ['application-dev.yml', 'application-local.yml', '.env']) {
  if (jarBuf.includes(Buffer.from(forbidden, 'utf8'))) {
    throw new Error(`JAR 内检出敏感本地文件 ${forbidden}，请先执行 mvn clean package 后再打包（不要复用旧 target 产物）`)
  }
}
fs.copyFileSync(path.join(targetDir, jar), path.join(pkgDir, 'demo.jar'))

// 2. 前端 dist
fs.cpSync(path.join(root, 'Frontend/dist'), path.join(pkgDir, 'dist'), { recursive: true })

// 3. deploy 配置脚本（不含 out 自身与打包脚本；.sh 强制转换为 LF 换行）
for (const f of fs.readdirSync(deployDir)) {
  const full = path.join(deployDir, f)
  // 排除本地真实环境变量文件（如 dopasteam.env、.env），仅允许 *.example 模板
  const isEnvFile = (f.endsWith('.env') || f.startsWith('.env.') || f === '.env') && !f.endsWith('.example')
  if (fs.statSync(full).isFile() && f !== 'build-package.mjs' && f !== 'README-DEPLOY.md' && !isEnvFile) {
    const dest = path.join(pkgDir, f)
    if (f.endsWith('.sh')) {
      fs.writeFileSync(dest, fs.readFileSync(full, 'utf8').replace(/\r\n/g, '\n'), 'utf8')
    } else {
      fs.copyFileSync(full, dest)
    }
  }
}

const zipPath = path.join(outDir, 'dopasteam-deploy.tar.gz')
fs.rmSync(zipPath, { force: true })
fs.rmSync(path.join(outDir, 'dopasteam-deploy.zip'), { force: true })
// 用 tar.gz：Linux 服务器自带 tar，无需额外安装 unzip
// 输出文件名使用相对路径并指定 cwd，避免 GNU tar 把盘符冒号误认为远程主机名
execFileSync(TAR, ['-czf', path.basename(zipPath), '-C', pkgDir, '.'], { cwd: outDir, stdio: 'inherit' })
const sizeMB = (fs.statSync(zipPath).size / 1024 / 1024).toFixed(2)
console.log(`部署包已生成: ${zipPath} (${sizeMB} MB，不含 asset 图片目录，图片单独上传 asset.tar.gz)`)

// 图片资产单独打包，首次部署或图片更新时上传到服务器 /tmp/asset.tar.gz，install.sh 会自动解压
const assetDir = path.join(root, 'asset')
if (fs.existsSync(assetDir)) {
  const assetTar = path.join(outDir, 'asset.tar.gz')
  if (!fs.existsSync(assetTar) || fs.statSync(assetTar).mtimeMs < fs.statSync(assetDir).mtimeMs) {
    console.log('正在打包 asset.tar.gz（约 190MB，jpg 本身已压缩，耗时约 15 秒）...')
    execFileSync(TAR, ['-czf', path.basename(assetTar), '-C', assetDir, '.'], { cwd: outDir, stdio: 'inherit' })
  }
  console.log(`图片资产包: ${assetTar} (${(fs.statSync(assetTar).size / 1024 / 1024).toFixed(2)} MB)`)
}
