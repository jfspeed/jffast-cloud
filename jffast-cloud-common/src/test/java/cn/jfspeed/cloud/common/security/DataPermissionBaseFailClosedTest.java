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
package cn.jfspeed.cloud.common.security;

import cn.jfspeed.common.core.context.AuditContext;
import cn.jfspeed.mybatis.config.DataScopeContext;
import cn.jfspeed.security.annotation.DataPermission;
import cn.jfspeed.security.aspect.DataPermissionAspect;
import cn.jfspeed.security.util.DataPermissionSqlBuilder;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 守护上游 fail-closed 数据权限语义（云版不再有自己的兜底切面）。
 *
 * <p>上游 {@code DataPermissionSqlBuilder.build(user == null)} 返回 {@code 1 = 0}，
 * 并引入 {@link DataScopeContext#markResolved()}（提交线程已判定 → 工作线程不重算），
 * 四态全部由基座覆盖，云版无需额外兜底切面。</p>
 *
 * <p>本类钉住这四个状态，防止将来同步把语义改回 fail-open。</p>
 *
 * @author jffast
 */
class DataPermissionBaseFailClosedTest {

    private static final String DENY_ALL = "1 = 0";

    private final DataPermissionAspect aspect = new DataPermissionAspect();

    @AfterEach
    void cleanThreadLocal() {
        DataScopeContext.clear();
        AuditContext.clear();
    }

    @Test
    @DisplayName("无登录态 + 未判定 ⇒ 1 = 0（不再退化成全量）")
    void deniesWithoutLoginAndWithoutResolvedMarker() throws Throwable {
        AtomicReference<String> observed = new AtomicReference<>("unset");

        aspect.around(pointObservingDataScope(observed), annotation());

        assertEquals(DENY_ALL, observed.get());
        assertNull(DataScopeContext.get(), "退出后不得残留片段");
    }

    @Test
    @DisplayName("无登录态 + 未判定 + 有 AuditContext 操作者 ⇒ 仍然拒绝（不能只凭操作者放行全量）")
    void stillDeniesWithAuditContextButNoResolvedMarker() throws Throwable {
        AuditContext.setUserId(7L);
        AtomicReference<String> observed = new AtomicReference<>("unset");

        aspect.around(pointObservingDataScope(observed), annotation());

        assertEquals(DENY_ALL, observed.get());
    }

    @Test
    @DisplayName("无登录态 + 已判定 + 有快照 ⇒ 保留快照（受限用户异步导出行集不变）")
    void keepsResolvedSnapshot() throws Throwable {
        DataScopeContext.set("a.dept_id = 102");
        DataScopeContext.markResolved();
        AtomicReference<String> observed = new AtomicReference<>("unset");

        aspect.around(pointObservingDataScope(observed), annotation());

        assertEquals("a.dept_id = 102", observed.get());
        assertEquals("a.dept_id = 102", DataScopeContext.get());
    }

    @Test
    @DisplayName("无登录态 + 已判定 + 空快照（超管）⇒ 不重算，保持全量视角")
    void keepsResolvedEmptySnapshotForSuperAdmin() throws Throwable {
        DataScopeContext.markResolved();
        AtomicReference<String> observed = new AtomicReference<>("unset");

        aspect.around(pointObservingDataScope(observed), annotation());

        assertNull(observed.get(), "已判定为不受限时不得被无登录态打成拒绝");
    }

    @Test
    @DisplayName("SQL 构建器：无登录用户 ⇒ 1 = 0")
    void builderDeniesWithoutUser() throws Throwable {
        assertEquals(DENY_ALL, DataPermissionSqlBuilder.build(null, annotation()));
    }

    private static DataPermission annotation() throws NoSuchMethodException {
        Method method = AnnotatedTarget.class.getDeclaredMethod("query");
        return method.getAnnotation(DataPermission.class);
    }

    private static ProceedingJoinPoint pointObservingDataScope(AtomicReference<String> observed) throws Throwable {
        ProceedingJoinPoint point = mock(ProceedingJoinPoint.class);
        when(point.proceed()).thenAnswer(invocation -> {
            observed.set(DataScopeContext.get());
            return null;
        });
        return point;
    }

    static class AnnotatedTarget {

        @DataPermission(deptField = "d.id", userField = "u.id")
        void query() {
            // 仅供反射读取注解元数据
        }
    }
}
