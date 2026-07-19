package io.github.jpfast.web.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.WebUtils;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.hutool.json.JSONUtil;
import io.github.jpfast.common.core.base.BaseConstant;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.common.core.exception.BusinessException;
import io.github.jpfast.common.core.util.IdUtils;
import io.github.jpfast.common.core.util.SensitiveMaskUtil;
import io.github.jpfast.common.security.util.LoginUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@RestControllerAdvice
public class GlobalExceptionConfig {

    @ExceptionHandler(value = BusinessException.class)
    public R processException(BusinessException e) {
        log.error("自定义异常，uri:{}==>{}", LoginUtil.getRequest().getRequestURI(),e.getLocalizedMessage());
        return R.error(e.getCode(), e.getMessage(), IdUtils.snowflakeShort());
    }

    @ResponseBody
    @ExceptionHandler(BindException.class)
    public R bindExceptionHandler(BindException ex) {
        StringBuilder sb = new StringBuilder();
        BindingResult bindingResult = ex.getBindingResult();
        if (bindingResult.hasErrors()) {
            for (int i = 0; i < bindingResult.getAllErrors().size(); i++) {
                ObjectError error = bindingResult.getAllErrors().get(i);
                sb.append((i == 0 ? "" : "\n") + error.getDefaultMessage());
            }
        }
        return R.error(400, sb.toString(), IdUtils.snowflakeShort());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseBody
    public R handler(ConstraintViolationException ex) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (ConstraintViolation violation : ex.getConstraintViolations()) {
            sb.append((++i == 1 ? "" : "\n") + violation.getMessage());
        }
        return R.error(400, sb.toString(), IdUtils.snowflakeShort());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseBody
    public R methodArgumentNotValidHandler(MethodArgumentNotValidException ex) {
        StringBuilder sb = new StringBuilder();
        BindingResult bindingResult = ex.getBindingResult();
        if (bindingResult.hasErrors()) {
            for (int i = 0; i < bindingResult.getAllErrors().size(); i++) {
                ObjectError error = bindingResult.getAllErrors().get(i);
                sb.append((i == 0 ? "" : "\n") + error.getDefaultMessage());
            }
        }
        return R.error(400, sb.toString(), IdUtils.snowflakeShort());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public R httpReqMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.error("请求方式不支持，uri:{}==>{}", LoginUtil.getRequest().getRequestURI(),e.getLocalizedMessage());
        return R.error(400, "请求方式不支持", IdUtils.snowflakeShort());
    }

    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ExceptionHandler(NotLoginException.class)
    public R notLoginException(NotLoginException e) {
        log.error("登录失效,uri:{}==>{}", LoginUtil.getRequest().getRequestURI(), e.getLocalizedMessage());
        return R.error(401, "登录失效，请重新登录", IdUtils.snowflakeShort());
    }

    @ExceptionHandler(NotPermissionException.class)
    public R notPermissionException(NotPermissionException e) {
        log.error("没有权限,uri:{}==>{}", LoginUtil.getRequest().getRequestURI(), e.getLocalizedMessage());
        return R.error(403, "没有该项操作的权限", IdUtils.snowflakeShort());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public R missingParameterException(MissingServletRequestParameterException e) {
        log.error("缺少请求参数, uri:{} ==> 参数：{} 类型:{}",
                LoginUtil.getRequest().getRequestURI(),
                e.getParameterName(),
                e.getParameterType());
        String message = String.format("请求缺少必要的参数 [%s]，请检查请求参数是否完整", e.getParameterName());
        return R.error(400, message, IdUtils.snowflakeShort());
    }

    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(NoResourceFoundException.class)
    public R noResourceFoundException(NoResourceFoundException e) {
        log.warn("请求资源不存在, uri:{}==>{}", LoginUtil.getRequest().getRequestURI(), e.getLocalizedMessage());
        return R.error(404, "请求资源不存在", IdUtils.snowflakeShort());
    }

    @ResponseStatus(HttpStatus.OK)
    @ExceptionHandler(Exception.class)
    public R exception(Exception e) throws IOException {
        HttpServletRequest request = LoginUtil.getRequest();

        String msg = BaseConstant.UNKNOWN_EXCEPTION;
        if (e instanceof NullPointerException){
            msg = "空指针异常";
        }else if (e instanceof SQLException){
            msg = "SQL异常";
        }
        R<Object> error = R.error(500, msg, IdUtils.snowflakeShort());
        String safeMessage = SensitiveMaskUtil.maskText(e.getMessage());
        String safeErrorJson = SensitiveMaskUtil.maskText(JSONUtil.toJsonStr(error));
        log.error("GlobalException: {} [uri: {}] [return：{}]", safeMessage, request.getRequestURI(),
                safeErrorJson, e);

        return error;
    }

    private String getRequestBody(HttpServletRequest request) {
        ContentCachingRequestWrapper requestWrapper =
                WebUtils.getNativeRequest(request, ContentCachingRequestWrapper.class);
        if (requestWrapper == null) {
            return "";
        }
        return new String(requestWrapper.getContentAsByteArray(), StandardCharsets.UTF_8);
    }

}
