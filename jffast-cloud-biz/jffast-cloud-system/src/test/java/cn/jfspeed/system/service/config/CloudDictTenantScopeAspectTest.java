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
package cn.jfspeed.system.service.config;

import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.common.security.domain.dto.LoginUser;
import cn.jfspeed.common.security.util.LoginUtil;
import cn.jfspeed.mybatis.config.DataScopeContext;
import cn.jfspeed.system.entity.SysDict;
import cn.jfspeed.system.mapper.SysDictMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 字典按 id 写的租户归属：本租户行可改、跨租户 403、平台行只有平台身份可改。
 *
 * @author jffast
 */
class CloudDictTenantScopeAspectTest {

    private SysDictMapper dictMapper;
    private CloudDictTenantScopeAspect aspect;

    @BeforeEach
    void setUp() {
        dictMapper = mock(SysDictMapper.class);
        aspect = new CloudDictTenantScopeAspect(dictMapper);
    }

    @AfterEach
    void cleanThreadLocal() {
        DataScopeContext.clear();
    }

    @Test
    @DisplayName("本租户按 id 更新：放行，且 tenant_id 固定为行原值")
    void ownTenantUpdateAllowed() throws Throwable {
        SysDict row = rowOf(1L);
        SysDict request = requestOf(11L, null);
        AtomicBoolean proceeded = new AtomicBoolean();

        try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class)) {
            login.when(LoginUtil::getLoginUser).thenReturn(loginUserOfTenant(1L));
            when(dictMapper.selectById(any())).thenReturn(row);

            aspect.applyTenantScope(point("updateById", request, proceeded));

            assertTrue(proceeded.get(), "本租户行应放行");
            assertEquals(1L, request.getTenantId(), "请求体传 null 不得把租户行改成平台行");
        }
    }

    @Test
    @DisplayName("跨租户按 id 更新：403，且不进入原方法")
    void crossTenantUpdateForbidden() throws Throwable {
        SysDict request = requestOf(11L, null);
        AtomicBoolean proceeded = new AtomicBoolean();

        try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class)) {
            login.when(LoginUtil::getLoginUser).thenReturn(loginUserOfTenant(1L));
            when(dictMapper.selectById(any())).thenReturn(rowOf(2L));

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> aspect.applyTenantScope(point("updateById", request, proceeded)));

            assertEquals(403, ex.getCode());
            assertTrue(!proceeded.get(), "被拒后不得执行原更新");
        }
    }

    @Test
    @DisplayName("平台行由租户身份改：403")
    void platformRowByTenantIdentityForbidden() throws Throwable {
        SysDict request = requestOf(11L, null);
        AtomicBoolean proceeded = new AtomicBoolean();

        try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class)) {
            login.when(LoginUtil::getLoginUser).thenReturn(loginUserOfTenant(1L));
            when(dictMapper.selectById(any())).thenReturn(rowOf(null));

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> aspect.applyTenantScope(point("updateById", request, proceeded)));

            assertEquals(403, ex.getCode());
            assertTrue(!proceeded.get());
        }
    }

    @Test
    @DisplayName("平台行由平台身份改：放行")
    void platformRowByPlatformIdentityAllowed() throws Throwable {
        SysDict request = requestOf(11L, null);
        AtomicBoolean proceeded = new AtomicBoolean();

        try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class)) {
            login.when(LoginUtil::getLoginUser).thenReturn(loginUserOfTenant(null));
            when(dictMapper.selectById(any())).thenReturn(rowOf(0L));

            aspect.applyTenantScope(point("updateById", request, proceeded));

            assertTrue(proceeded.get());
        }
    }

    @Test
    @DisplayName("跨租户按 id 删除：403，且不进入原方法")
    void crossTenantDeleteForbidden() throws Throwable {
        AtomicBoolean proceeded = new AtomicBoolean();

        try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class)) {
            login.when(LoginUtil::getLoginUser).thenReturn(loginUserOfTenant(1L));
            when(dictMapper.selectById(any())).thenReturn(rowOf(2L));

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> aspect.applyTenantScope(point("removeById", 31L, proceeded)));

            assertEquals(403, ex.getCode());
            assertTrue(!proceeded.get());
        }
    }

    @Test
    @DisplayName("本租户按 id 删除：放行")
    void ownTenantDeleteAllowed() throws Throwable {
        AtomicBoolean proceeded = new AtomicBoolean();

        try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class)) {
            login.when(LoginUtil::getLoginUser).thenReturn(loginUserOfTenant(1L));
            when(dictMapper.selectById(any())).thenReturn(rowOf(1L));

            aspect.applyTenantScope(point("removeById", 31L, proceeded));

            assertTrue(proceeded.get());
        }
    }

    @Test
    @DisplayName("行不存在：保持原语义（影响 0 行），不误报 403")
    void missingRowKeepsOriginalSemantics() throws Throwable {
        SysDict request = requestOf(11L, null);
        AtomicBoolean proceeded = new AtomicBoolean();

        try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class)) {
            login.when(LoginUtil::getLoginUser).thenReturn(loginUserOfTenant(1L));
            when(dictMapper.selectById(any())).thenReturn(null);

            aspect.applyTenantScope(point("updateById", request, proceeded));

            assertTrue(proceeded.get());
        }
    }

    @Test
    @DisplayName("非按 id 的方法不触发归属查询")
    void nonIdMethodSkipsOwnershipQuery() throws Throwable {
        AtomicBoolean proceeded = new AtomicBoolean();

        try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class)) {
            login.when(LoginUtil::getLoginUser).thenReturn(loginUserOfTenant(1L));

            aspect.applyTenantScope(point("getByDictCode", "sys_status", proceeded));

            assertTrue(proceeded.get());
            verify(dictMapper, never()).selectById(any());
        }
    }

    @Test
    @DisplayName("退出后恢复进入前的数据权限上下文")
    void restoresPreviousDataScope() throws Throwable {
        DataScopeContext.set("outer_scope = 1");
        AtomicBoolean proceeded = new AtomicBoolean();

        try (MockedStatic<LoginUtil> login = mockStatic(LoginUtil.class)) {
            login.when(LoginUtil::getLoginUser).thenReturn(loginUserOfTenant(1L));

            aspect.applyTenantScope(point("getByDictCode", "sys_status", proceeded));
        }

        assertEquals("outer_scope = 1", DataScopeContext.get());
        DataScopeContext.clear();
        assertNull(DataScopeContext.get());
    }

    private static LoginUser loginUserOfTenant(Long tenantId) {
        LoginUser user = new LoginUser();
        user.setId(100L);
        user.setTenantId(tenantId);
        return user;
    }

    private static SysDict rowOf(Long tenantId) {
        SysDict row = new SysDict();
        row.setId(11L);
        row.setTenantId(tenantId);
        return row;
    }

    private static SysDict requestOf(Long id, Long tenantId) {
        SysDict dict = new SysDict();
        dict.setId(id);
        dict.setTenantId(tenantId);
        return dict;
    }

    private static ProceedingJoinPoint point(String method, Object arg, AtomicBoolean proceeded) throws Throwable {
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(pjp.getSignature()).thenReturn(signature);
        when(signature.getName()).thenReturn(method);
        when(pjp.getArgs()).thenReturn(new Object[]{arg});
        when(pjp.proceed()).thenAnswer(invocation -> {
            proceeded.set(true);
            return true;
        });
        return pjp;
    }
}
