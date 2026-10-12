/*
 * Copyright 2024-2026 jffast
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.jfspeed.web.config;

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

import cn.hutool.json.JSONUtil;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.common.core.util.IdUtils;
import cn.jfspeed.common.core.util.SensitiveMaskUtil;
import cn.jfspeed.common.security.util.LoginUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;


/**
 * @author jffast
 */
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

    // 说明：Sa-Token 的两个处理器（NotLoginException / NotPermissionException）已移到
    // SaTokenExceptionConfig，并用 @ConditionalOnClass 守卫。原因见那个类的 javadoc：
    // 本 starter 的 sa-token-core 是 provided，若应用没引 Sa-Token，本类因方法签名引用
    // Sa-Token 类型而在类自省时抛 NoClassDefFoundError，会导致整个应用起不来。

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

    /**
     * 兜底异常：返回 HTTP 500 + 业务 code=500。
     * 此前 @ResponseStatus(OK) 导致网关/监控按 HTTP 2xx 计数，5xx 告警恒为 0。
     */
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(Exception.class)
    public R exception(Exception e) {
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
