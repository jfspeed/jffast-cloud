package io.github.jpfast.system.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;

import io.github.jpfast.common.security.domain.dto.LoginUser;
import io.github.jpfast.common.security.spi.LoginPolicyProvider;
import io.github.jpfast.common.security.util.LoginUtil;
import io.github.jpfast.common.security.util.RSAUtil;
import io.github.jpfast.common.web.domain.dto.R;
import io.github.jpfast.system.domain.dto.SysPasswordRequest;

/**
 * updatePassword 越权与安全边界用例（P2 整改）。
 * <p>
 * 断言：请求体 userId 与登录态不一致时直接拒绝，不触达 RSA / DB。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysUserControllerUpdatePasswordTest {

    @Mock
    private ObjectProvider<LoginPolicyProvider> loginPolicyProvider;

    @InjectMocks
    private SysUserController controller;

    private static LoginUser loginAs(Long id) {
        LoginUser user = new LoginUser();
        user.setId(id);
        user.setUserName("admin");
        return user;
    }

    private static SysPasswordRequest request(Long userId) {
        SysPasswordRequest req = new SysPasswordRequest();
        req.setUserId(userId);
        req.setOldPassword("old-rsa-cipher");
        req.setNewPassword("new-rsa-cipher");
        return req;
    }

    @Nested
    @DisplayName("POST /sys/user/updatePassword")
    class UpdatePasswordEndpoint {

        @Test
        @DisplayName("userId 与登录态不一致时应拒绝越权改密")
        void shouldRejectWhenUserIdMismatch() throws Exception {
            try (MockedStatic<LoginUtil> mocked = mockStatic(LoginUtil.class)) {
                mocked.when(LoginUtil::getLoginUser).thenReturn(loginAs(1L));

                R<?> r = controller.updatePassword(request(999L));

                assertNotEquals(200, r.getCode());
                assertEquals("只能修改本人密码", r.getMessage());
            }
        }

        @Test
        @DisplayName("userId 为空时以登录态为准；解密失败返回「数据解密失败」而非越权文案")
        void shouldUseLoginIdWhenUserIdAbsent() throws Exception {
            try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class);
                 MockedStatic<RSAUtil> rsa = mockStatic(RSAUtil.class)) {
                login.when(LoginUtil::getLoginUser).thenReturn(loginAs(1L));
                rsa.when(() -> RSAUtil.decryptPwd(org.mockito.ArgumentMatchers.anyString())).thenReturn(null);

                R<?> r = controller.updatePassword(request(null));

                assertNotEquals(200, r.getCode());
                assertEquals("数据解密失败", r.getMessage());
            }
        }
    }
}
