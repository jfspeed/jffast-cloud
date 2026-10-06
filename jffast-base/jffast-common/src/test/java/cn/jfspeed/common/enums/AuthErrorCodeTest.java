package cn.jfspeed.common.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import cn.jfspeed.common.core.enums.AuthErrorCode;
import cn.jfspeed.common.core.exception.BusinessException;

/**
 * @author jffast
 */
class AuthErrorCodeTest {

    @Test
    @DisplayName("LOGIN_EXPIRED 应为 1003 且 message 非空")
    void loginExpiredShouldBe1003() {
        assertEquals(1003, AuthErrorCode.LOGIN_EXPIRED.getCode());
        assertNotNull(AuthErrorCode.LOGIN_EXPIRED.getMsg());
        assertFalse(AuthErrorCode.LOGIN_EXPIRED.getMsg().isEmpty());
    }

    @Test
    @DisplayName("BusinessException(IErrorCode) 应带上 code/msg")
    void businessExceptionShouldCarryCodeAndMsg() {
        BusinessException ex = new BusinessException(AuthErrorCode.LOGIN_EXPIRED);
        assertEquals(1003, ex.getCode());
        assertEquals(AuthErrorCode.LOGIN_EXPIRED.getMsg(), ex.getMessage());
    }
}
