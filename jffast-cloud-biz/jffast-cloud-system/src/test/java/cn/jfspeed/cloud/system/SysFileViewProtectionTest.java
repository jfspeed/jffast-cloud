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
package cn.jfspeed.cloud.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.common.security.util.FileUrlSignUtil;
import cn.jfspeed.file.config.FileOwnershipProperties;
import cn.jfspeed.file.service.FileStorageService;
import cn.jfspeed.file.service.FileUrlSigner;
import cn.jfspeed.system.controller.SysFileViewController;
import cn.jfspeed.system.entity.SysFile;
import cn.jfspeed.system.service.FileUrlSignService;
import cn.jfspeed.system.service.SysFileService;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysFileViewProtectionTest {

    private static final long FILE_ID = 9L;
    private static final long TENANT_ID = 0L;
    private static final long OWNER_ID = 7L;
    private static final String SECRET = "test-only-file-sign-secret";
    private static final String STORAGE_PATH = "private/report.txt";

    @Mock
    private FileStorageService fileStorageService;
    @Mock
    private SysFileService sysFileService;

    private FileUrlSigner signer;
    private SysFileViewController controller;

    @BeforeEach
    void setUp() {
        FileOwnershipProperties properties = new FileOwnershipProperties();
        properties.getSign().setSecret(SECRET);
        signer = new FileUrlSigner(properties);
        controller = new SysFileViewController();
        ReflectionTestUtils.setField(controller, "fileStorageService", fileStorageService);
        ReflectionTestUtils.setField(controller, "sysFileService", sysFileService);
        ReflectionTestUtils.setField(controller, "fileUrlSigner", signer);
    }

    @Test
    @DisplayName("有效票据：匿名直显字节，并设置 inline/nosniff/sandbox 安全头")
    void validTicketStreamsWithSecurityHeaders() throws Exception {
        SysFile file = file(FILE_ID, TENANT_ID);
        when(sysFileService.getById(FILE_ID)).thenReturn(file);
        when(fileStorageService.open(STORAGE_PATH))
                .thenReturn(new ByteArrayInputStream("abc".getBytes(StandardCharsets.UTF_8)));
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        HttpServletResponse response = response(sink);

        controller.view(FILE_ID, signer.sign(FILE_ID, TENANT_ID), response);

        assertEquals("abc", sink.toString(StandardCharsets.UTF_8));
        verify(response).setContentType("text/plain");
        verify(response).setHeader("Content-Disposition", "inline");
        verify(response).setHeader("X-Content-Type-Options", "nosniff");
        verify(response).setHeader("Content-Security-Policy",
                "sandbox; default-src 'none'; style-src 'unsafe-inline'");
    }

    @Test
    @DisplayName("缺失、畸形、篡改、过期票据统一拒绝，且不查记录/存储")
    void invalidTicketsFailClosed() {
        String tampered = signer.sign(FILE_ID, TENANT_ID) + "x";
        String expired = FileUrlSignUtil.sign(FILE_ID, TENANT_ID,
                System.currentTimeMillis() / 1000L - 1, SECRET);
        for (String ticket : new String[]{null, "not-a-ticket", tampered, expired}) {
            BusinessException error = assertThrows(BusinessException.class,
                    () -> controller.view(FILE_ID, ticket, mock(HttpServletResponse.class)));
            assertUniformFailure(error);
        }
        verify(sysFileService, never()).getById(anyLong());
        verify(fileStorageService, never()).open(anyString());
    }

    @Test
    @DisplayName("票据文件 ID 与路径 ID 不一致时拒绝")
    void mismatchedFileIdIsDenied() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> controller.view(FILE_ID, signer.sign(FILE_ID + 1, TENANT_ID), mock(HttpServletResponse.class)));
        assertUniformFailure(error);
        verify(sysFileService, never()).getById(anyLong());
    }

    @Test
    @DisplayName("票据租户与记录租户不一致时拒绝，不泄露存储定位键")
    void crossTenantTicketIsDenied() {
        when(sysFileService.getById(FILE_ID)).thenReturn(file(FILE_ID, TENANT_ID));

        BusinessException error = assertThrows(BusinessException.class,
                () -> controller.view(FILE_ID, signer.sign(FILE_ID, TENANT_ID + 1), mock(HttpServletResponse.class)));

        assertUniformFailure(error);
        assertTrue(!error.getMessage().contains(STORAGE_PATH));
        verify(fileStorageService, never()).open(anyString());
    }

    @Test
    @DisplayName("记录不存在或存储键为空时统一拒绝")
    void missingRecordOrStorageKeyIsDenied() {
        when(sysFileService.getById(FILE_ID)).thenReturn(null);
        assertUniformFailure(assertThrows(BusinessException.class,
                () -> controller.view(FILE_ID, signer.sign(FILE_ID, TENANT_ID), mock(HttpServletResponse.class))));

        SysFile blankUrl = file(FILE_ID, TENANT_ID);
        blankUrl.setUrl(" ");
        when(sysFileService.getById(FILE_ID)).thenReturn(blankUrl);
        assertUniformFailure(assertThrows(BusinessException.class,
                () -> controller.view(FILE_ID, signer.sign(FILE_ID, TENANT_ID), mock(HttpServletResponse.class))));
        verify(fileStorageService, never()).open(anyString());
    }

    @Test
    @DisplayName("存储读取异常统一为文件不存在，不返回底层路径或异常")
    void storageFailureIsMasked() throws Exception {
        when(sysFileService.getById(FILE_ID)).thenReturn(file(FILE_ID, TENANT_ID));
        when(fileStorageService.open(STORAGE_PATH)).thenThrow(new IllegalStateException(STORAGE_PATH));

        BusinessException error = assertThrows(BusinessException.class,
                () -> controller.view(FILE_ID, signer.sign(FILE_ID, TENANT_ID), mock(HttpServletResponse.class)));

        assertUniformFailure(error);
        assertTrue(!error.getMessage().contains(STORAGE_PATH));
    }

    @Test
    @DisplayName("signed-url 签发先做 owner/租户归属查询，通过后才签名")
    void signingRequiresOwnedRecord() {
        FileUrlSignService signService = new FileUrlSignService(sysFileService, signer);
        when(sysFileService.currentOwnerId()).thenReturn(OWNER_ID);
        when(sysFileService.getOwnedFile(FILE_ID, OWNER_ID)).thenReturn(file(FILE_ID, TENANT_ID));

        String url = signService.signOwned(FILE_ID);

        assertTrue(url.startsWith(FileUrlSignService.VIEW_PATH_PREFIX + FILE_ID + "?ticket="));
        verify(sysFileService).getOwnedFile(FILE_ID, OWNER_ID);
        verify(sysFileService, never()).getById(FILE_ID);
    }

    @Test
    @DisplayName("signed-url 归属/租户不通过时不签发")
    void signingRejectsUnownedRecord() {
        FileUrlSignService signService = new FileUrlSignService(sysFileService, signer);
        when(sysFileService.currentOwnerId()).thenReturn(OWNER_ID);
        when(sysFileService.getOwnedFile(FILE_ID, OWNER_ID)).thenReturn(null);

        assertUniformFailure(assertThrows(BusinessException.class, () -> signService.signOwned(FILE_ID)));
    }

    private static SysFile file(long id, long tenantId) {
        SysFile file = new SysFile();
        file.setId(id);
        file.setTenantId(tenantId);
        file.setUrl(STORAGE_PATH);
        file.setMime("text/plain");
        return file;
    }

    private static void assertUniformFailure(BusinessException error) {
        assertEquals(FileUrlSignUtil.INVALID_MESSAGE, error.getMessage());
        assertEquals(400, error.getCode());
    }

    private static HttpServletResponse response(ByteArrayOutputStream sink) throws Exception {
        HttpServletResponse response = mock(HttpServletResponse.class);
        ServletOutputStream output = new ServletOutputStream() {
            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setWriteListener(WriteListener listener) {
            }

            @Override
            public void write(int value) {
                sink.write(value);
            }
        };
        when(response.getOutputStream()).thenReturn(output);
        return response;
    }
}
