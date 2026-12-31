package com.example.demo.handler;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import com.example.demo.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

//统一异常拦截类
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotPermissionException.class)
    public Result notPermissionException(NotPermissionException e){
        SaHolder.getResponse().setStatus(403);
        return Result.error(403, "没有访问权限", null);
    }

    @ExceptionHandler(NotRoleException.class)
    public Result notRoleException(NotRoleException e){
        SaHolder.getResponse().setStatus(403);
        return Result.error(403, "没有访问权限", null);
    }

    /**
     * 参数类型不匹配（如 /game/abc 传给 Long 类型 id）：返回统一提示，不回显内部类名或异常详情
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result typeMismatch(MethodArgumentTypeMismatchException e){
        log.warn("参数类型不匹配: {}", e.getName());
        return Result.error("请求参数格式不正确");
    }

    /**
     * 请求体 JSON 格式错误或类型不符
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result messageNotReadable(HttpMessageNotReadableException e){
        // 不回显/记录解析器原始 message，其中可能截取到用户提交的密码、邮箱等原始输入片段
        log.warn("请求体解析失败: {}", e.getClass().getSimpleName());
        return Result.error("请求体格式不正确，请提交合法 JSON");
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, HttpRequestMethodNotSupportedException.class})
    public Result badRequest(Exception e){
        return Result.error("请求参数或请求方式不正确");
    }

    /**
     * 数据库访问异常：只返回友好提示，不回显 SQL 语句、表名、列名等敏感信息
     */
    @ExceptionHandler(DataAccessException.class)
    public Result dataAccessException(DataAccessException e){
        String msg = String.valueOf(e.getMessage());
        if (msg.contains("User limit reached: max 200 users")) {
            log.warn("触发器拦截：用户总数已达 200 上限");
            return Result.error("用户总数已达上限（最多 200 人），暂不支持新用户注册");
        }
        // MyBatis/JDBC 异常 message 通常附带完整 SQL 与绑定参数（密码哈希、邮箱、IP、设备指纹等），日志只记 SQLState/错误码
        log.error("数据库异常: {}", sqlErrorSummary(e));
        return Result.error("数据操作失败，请检查输入后重试");
    }

    private String sqlErrorSummary(Throwable e) {
        for (Throwable cur = e; cur != null; cur = cur.getCause()) {
            if (cur instanceof java.sql.SQLException sqlEx) {
                return sqlEx.getClass().getSimpleName()
                        + "(SQLState=" + sqlEx.getSQLState() + ", errorCode=" + sqlEx.getErrorCode() + ")";
            }
        }
        return e.getClass().getSimpleName();
    }

    /**
     * 业务异常：仅 Service 中主动 new RuntimeException("中文业务提示") 时返回原提示；
     * 其它框架/内部 RuntimeException 不直接回显 message，防止内部实现细节泄露。
     */
    @ExceptionHandler(RuntimeException.class)
    public Result runtimeException(RuntimeException e){
        if (e.getClass() == RuntimeException.class) {
            log.warn("业务异常：{}", e.getMessage());
            return Result.error(e.getMessage());
        }
        log.error("内部运行时异常", e);
        return Result.error("请求处理失败，请稍后再试");
    }

    /**
     * 兜底异常
     */
    @ExceptionHandler(Exception.class)
    public Result exception(Exception e){
        log.error("系统异常", e);
        return Result.error("服务器开小差了，请稍后再试");
    }
}
