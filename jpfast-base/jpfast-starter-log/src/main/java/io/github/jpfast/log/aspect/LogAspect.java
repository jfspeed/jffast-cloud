package io.github.jpfast.log.aspect;

import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.json.JSONUtil;
import io.github.jpfast.common.core.util.generator.IdUtils;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.log.annotation.SLog;
import io.github.jpfast.common.security.domain.dto.LoginUser;
import io.github.jpfast.common.core.exception.BusinessException;
import io.github.jpfast.common.web.util.IPUtil;
import io.github.jpfast.common.security.util.LoginUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.sql.SQLException;

@Slf4j
@Aspect
public class LogAspect {

    @Pointcut("@annotation(io.github.jpfast.log.annotation.SLog)")
    public void log() {
    }

    @Around("log()")
    public Object doAround(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        SLog annotation = signature.getMethod().getAnnotation(SLog.class);

        Object res = null;
        Throwable error = null;
        try {
            res = joinPoint.proceed();
            return res;
        } catch (Throwable e) {
            error = e;
            throw e;
        } finally {
            try {
                saveLog(joinPoint, annotation, res, error, System.currentTimeMillis() - startTime);
            } catch (Exception e) {
                log.error("记录操作日志失败", e);
            }
        }
    }

    private void saveLog(ProceedingJoinPoint joinPoint, SLog annotation, Object res, Throwable error, long duration) {
        if (annotation == null) {
            return;
        }

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return;
        }
        HttpServletRequest request = attributes.getRequest();
        HttpServletResponse response = attributes.getResponse();

        LoginUser user = LoginUtil.getLoginUser();
        String userName = user != null ? user.getUserName() : "unknown";
        String state;
        String info;

        if (error != null) {
            state = "失败";
            R<Object> errorRes = buildErrorResponse(error);
            String errorOutput = "";
            try {
                errorOutput = errorRes != null ? JSONUtil.toJsonStr(errorRes) : "";
            } catch (Exception ex) {
                errorOutput = "{\"code\":500,\"message\":\"" + error.getClass().getSimpleName() + "\"}";
            }
            if (errorOutput.length() > 500) {
                errorOutput = errorOutput.substring(0, 500) + "...";
            }
            info = userName + annotation.title() + "失败：" + error.getMessage()
                    + (StrUtil.isNotBlank(errorOutput) ? " | 错误返回：" + errorOutput : "");
        } else {
            if (response != null && response.getStatus() != 200) {
                state = "失败";
                info = userName + annotation.title() + "失败";
            } else if (res == null) {
                state = "失败";
                info = userName + annotation.title() + "失败：null";
            } else if (res instanceof R) {
                R r = (R) res;
                if (r.getCode() != null && !r.getCode().equals(200)) {
                    state = "失败";
                    info = userName + annotation.title() + "失败：" + r.getMessage();
                } else {
                    state = "成功";
                    info = userName + annotation.title() + "成功";
                }
            } else {
                state = "成功";
                info = userName + annotation.title() + "成功";
            }
        }

        saveSysLogViaReflection(IPUtil.getIpAddress(request), annotation.title(),
                ((MethodSignature) joinPoint.getSignature()).getMethod().getName(),
                userName, state, info);
    }

    private void saveSysLogViaReflection(String ip, String title, String methodName, String userName, String state, String info) {
        try {
            Class<?> sysLogClass = Class.forName("io.github.jpfast.system.entity.SysLog");
            Object sysLog = sysLogClass.getConstructor(String.class, String.class, String.class)
                    .newInstance(ip, title, methodName);
            sysLogClass.getMethod("setId", Long.class).invoke(sysLog, IdUtils.snowflakeShort());
            Long userId = LoginUtil.getLoginUserId();
            sysLogClass.getMethod("setCreateBy", Long.class).invoke(sysLog, userId);
            sysLogClass.getMethod("setState", String.class).invoke(sysLog, state);
            // 对日志信息进行脱敏处理，防止密码等敏感信息泄露
            String maskedInfo = maskSensitiveInfo(info);
            sysLogClass.getMethod("setInfo", String.class).invoke(sysLog, maskedInfo);

            Class<?> sysLogServiceClass = Class.forName("io.github.jpfast.system.service.SysLogService");
            Object sysLogService = SpringUtil.getBean(sysLogServiceClass);
            sysLogServiceClass.getMethod("save", Object.class).invoke(sysLogService, sysLog);
        } catch (ClassNotFoundException e) {
            log.debug("SysLog/SysLogService not available, skipping log save");
        } catch (Exception e) {
            log.error("保存操作日志失败", e);
        }
    }

    /**
     * 敏感信息脱敏
     * 对 password、pwd、phone、idCard 等字段值进行掩码处理
     */
    private String maskSensitiveInfo(String info) {
        if (StrUtil.isBlank(info)) {
            return info;
        }
        // 脱敏 password=xxx、pwd=xxx、"password":"xxx" 等模式
        String masked = info
                .replaceAll("(?i)(password|pwd|passwd)[\"']?\\s*[:=]\\s*[\"']?[^\"'&,\\s}]+", "$1=******")
                // 脱敏手机号（11位数字，保留前3后4）
                .replaceAll("(?<=\\D)(1[3-9]\\d)\\d{4}(\\d{4})(?=\\D|$)", "$1****$2");
        return masked;
    }

    private R<Object> buildErrorResponse(Throwable error) {
        if (error instanceof BusinessException) {
            BusinessException be = (BusinessException) error;
            return R.error(be.getCode(), be.getMessage());
        }
        if (error instanceof NullPointerException) {
            return R.error("空指针异常");
        }
        if (error instanceof SQLException) {
            return R.error("SQL异常");
        }
        return R.error(error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName());
    }
}
