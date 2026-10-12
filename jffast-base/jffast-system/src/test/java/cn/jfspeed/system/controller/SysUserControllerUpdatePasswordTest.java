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
package cn.jfspeed.system.controller;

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

import cn.jfspeed.common.security.domain.dto.LoginUser;
import cn.jfspeed.common.security.spi.LoginPolicyProvider;
import cn.jfspeed.common.security.util.LoginUtil;
import cn.jfspeed.common.security.util.RSAUtil;
import cn.jfspeed.common.web.domain.dto.R;
import cn.jfspeed.system.domain.dto.SysPasswordRequest;

/**
 * updatePassword 越权与安全边界用例（P2 整改）。
 * <p>
 * 断言：请求体 userId 与登录态不一致时直接拒绝，不触达 RSA / DB。
 *
 * @author jffast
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
