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
package cn.jfspeed.common.core.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 代码生成器产物回归测试。
 *
 * <p>为什么存在：生成器产出的 Controller / DTO / 菜单 SQL 是「新模块能不能跑起来」的第一道闸，
 * 但它们此前完全没有测试护栏。以下两条是已经真实发生过的缺陷，且都只在运行期/门禁时才暴露：
 * <ul>
 *   <li><b>Request DTO 缺 id</b>：update 端点用 {@code @DistributedLock(key = "'x:' + #req.id")}
 *       并依赖 {@code service.updateById(entity)}，DTO 无 id 时 SpEL 求值抛
 *       {@code SpelEvaluationException} → 修改操作直接 500。</li>
 *   <li><b>Controller 缺 @SaCheckPermission</b>：生成的新模块端点会在
 *       {@code EndpointPermissionAnnotationTest} 权限硬门禁上 FAIL。</li>
 * </ul>
 * 数据源用 Mockito 桩（不引入 H2 等新依赖）：只喂 {@code getColumns}/{@code getTables} 的元数据，
 * 不落盘、不连库。
 *
 * @author jffast
 */
class CodeGeneratorTest {

    private static final String TABLE = "demo_example";
    private static final String PKG = "demo";

    /** 与 generateController 同源推导：frontendModule = packageName，pageName = 类名首字母小写 */
    private static final String PERM_PREFIX = "demo:demoExample:";

    @Test
    @DisplayName("crud：DTO 必须含 id，Controller 必须带 @SaCheckPermission，菜单 perms 与 Controller 同源")
    void crudArtifactsMustBeGuarded() throws Exception {
        CodeGenerator.GeneratedCode code = newGenerator().generate(TABLE, PKG, "jffast", false);

        // —— DTO：无条件生成，且 id 必须在（update 的 #req.id / updateById 依赖主键）——
        assertNotNull(code.dtoRequest(), "Request DTO 必须无条件生成（Controller 已引用它）");
        assertTrue(code.dtoRequest().contains("public class DemoExampleRequest {"),
                "DTO 类名应为 DemoExampleRequest");
        assertTrue(code.dtoRequest().contains("private Long id;"),
                "Request DTO 必须包含 id 字段，否则 update 的 @DistributedLock(#req.id) 会 500");
        assertNull(code.dtoQueryRequest(), "includeDto=false 时不应生成 QueryRequest");

        // —— Controller：四个写读端点都必须有权限码，且 update 的锁 key 用 #req.id ——
        String controller = code.controller();
        assertTrue(controller.contains("@RequestBody @Valid DemoExampleRequest req"),
                "create/update 应接收 @RequestBody @Valid Request DTO");
        assertTrue(controller.contains("#req.id"), "update 的分布式锁 key 应引用 #req.id");
        for (String action : List.of("view", "add", "update", "delete")) {
            assertTrue(controller.contains("\"" + PERM_PREFIX + action + "\""),
                    "Controller 缺少 @SaCheckPermission 权限码：" + PERM_PREFIX + action);
        }

        // —— 菜单 SQL：按钮 perms 必须与 Controller 的权限码完全同源，否则「后端要权限、菜单没配」即无权 ——
        String menuSql = code.menuSql();
        for (String action : List.of("view", "add", "update", "delete")) {
            assertTrue(menuSql.contains("'" + PERM_PREFIX + action + "'"),
                    "菜单 SQL 缺少按钮 perms：" + PERM_PREFIX + action);
        }
        assertTrue(menuSql.contains("'C'"), "菜单 SQL 应包含一个菜单(C)行");
        assertTrue(menuSql.contains("'F'"), "菜单 SQL 应包含按钮(F)行");
    }

    @Test
    @DisplayName("crud：includeDto=true 时额外生成 QueryRequest")
    void queryRequestGeneratedWhenIncludeDto() throws Exception {
        CodeGenerator.GeneratedCode code = newGenerator().generate(TABLE, PKG, "jffast", true);
        assertNotNull(code.dtoQueryRequest(), "includeDto=true 时应生成 QueryRequest");
        assertTrue(code.dtoQueryRequest().contains("public class DemoExampleQueryRequest {"));
    }

    @Test
    @DisplayName("tree：Controller 同样带 @SaCheckPermission，DTO 同样含 id")
    void treeArtifactsMustBeGuarded() throws Exception {
        CodeGenerator.GeneratedCode code = newGenerator()
                .generate(TABLE, PKG, "jffast", false, "tree", null, null, null, null, null);

        assertEquals("tree", code.genType());
        assertTrue(code.dtoRequest().contains("private Long id;"));
        for (String action : List.of("view", "add", "update", "delete")) {
            assertTrue(code.controller().contains("\"" + PERM_PREFIX + action + "\""),
                    "树表 Controller 缺少 @SaCheckPermission 权限码：" + PERM_PREFIX + action);
        }
        assertTrue(code.menuSql().contains("'" + PERM_PREFIX + "delete'"),
                "树表菜单 SQL 缺少删除按钮 perms");
    }

    // ------------------------------------------------------------------
    // Mockito 桩：只提供 getColumns / getTables 元数据；prepareStatement 返回 null
    // → generateMenuSql 走 catch 分支取默认 parentId/sort（不影响权限码断言）。
    // ------------------------------------------------------------------

    private CodeGenerator newGenerator() throws Exception {
        Connection conn = mock(Connection.class);
        DatabaseMetaData meta = mock(DatabaseMetaData.class);
        when(conn.getCatalog()).thenReturn("jffast_test");
        when(conn.getMetaData()).thenReturn(meta);
        when(meta.getTables(any(), any(), any(), any())).thenAnswer(inv -> tableResultSet());
        when(meta.getColumns(any(), any(), any(), any())).thenAnswer(inv -> columnResultSet());

        DataSource ds = mock(DataSource.class);
        when(ds.getConnection()).thenReturn(conn);

        CodeGenerator generator = new CodeGenerator();
        generator.setDataSource(ds);
        return generator;
    }

    private ResultSet tableResultSet() throws Exception {
        return resultSet(List.of(Map.of("TABLE_NAME", TABLE, "REMARKS", "示例表")));
    }

    private ResultSet columnResultSet() throws Exception {
        return resultSet(List.of(
                column("id", "BIGINT", 20, "主键"),
                column("name", "VARCHAR", 50, "名称"),
                column("status", "TINYINT", 4, "状态"),
                column("remark", "VARCHAR", 255, "备注"),
                column("tenant_id", "BIGINT", 20, "租户ID"),
                column("create_time", "DATETIME", 0, "创建时间")
        ));
    }

    private Map<String, Object> column(String name, String type, int size, String comment) {
        return Map.of("COLUMN_NAME", name, "TYPE_NAME", type, "COLUMN_SIZE", size, "REMARKS", comment);
    }

    private ResultSet resultSet(List<Map<String, Object>> rows) throws Exception {
        ResultSet rs = mock(ResultSet.class);
        AtomicInteger idx = new AtomicInteger(-1);
        when(rs.next()).thenAnswer(inv -> idx.incrementAndGet() < rows.size());
        when(rs.getString(anyString())).thenAnswer(inv -> {
            Object value = rows.get(idx.get()).get(inv.getArgument(0, String.class));
            return value == null ? null : String.valueOf(value);
        });
        when(rs.getInt(anyString())).thenAnswer(inv -> {
            Object value = rows.get(idx.get()).get(inv.getArgument(0, String.class));
            return value instanceof Number number ? number.intValue() : 0;
        });
        return rs;
    }
}