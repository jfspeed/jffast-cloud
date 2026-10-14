package cn.jfspeed.gateway.filter;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.util.AntPathMatcher;

/**
 * 网关路由与白名单一致性门禁（纯单测，无 Spring 上下文，离线可跑）。
 * <p>
 * 锁定的历史坑位：
 * <ul>
 *   <li>改路由前缀忘改白名单：白名单必须是“未去前缀”原始 URI（servlet Filter 在
 *       StripPrefix 之前执行），写成 {@code /sys/**} 会导致登录/回调被 401 拦掉；</li>
 *   <li>漏 {@code /api/ws/**} 白名单：浏览器 WebSocket 不能带 header，握手恒 401，
 *       表现为“实时铃铛静默不工作”，无报错无日志；</li>
 *   <li>漏 StripPrefix：下游控制器路径与 Base 不一致，全路由 404。</li>
 * </ul>
 * 新增路由/白名单项时同步更新本测试的期望集合（有意失败，提醒双边检查）。
 *
 * @author jffast
 */
class GatewayRouteWhitelistTest {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    /** 改 yml 路由后必须同步改这里（有意硬编码，防只改一半）。 */
    private static final List<String> REQUIRED_ROUTE_PREFIXES = List.of(
            "/api/sys/",
            "/api/social/",
            "/api/flow/",
            "/api/demo/",
            "/api/upload/",
            "/api/ws/");

    /** 白名单必须放行的关键路径（静默失败 Top3）。 */
    private static final Map<String, String> REQUIRED_WHITELIST_SAMPLES = new LinkedHashMap<>();

    static {
        REQUIRED_WHITELIST_SAMPLES.put("/api/sys/login", "登录入口，被拦则全站不可用");
        REQUIRED_WHITELIST_SAMPLES.put("/api/sys/rsaPublicKey", "登录密码加密用的 RSA 公钥，被拦则前端拿不到公钥、阻止提交，登录按钮点不下去");
        REQUIRED_WHITELIST_SAMPLES.put("/api/social/callback", "社交登录回调，被拦则 OAuth2 走不通");
        REQUIRED_WHITELIST_SAMPLES.put("/api/upload/2026/avatar.png", "上传静态资源，被拦则登录页头像 401");
        REQUIRED_WHITELIST_SAMPLES.put("/api/ws", "WebSocket 握手，被拦则实时铃铛静默失效");
    }

    @Test
    @DisplayName("网关路由：每个路由有 Path 断言；非文档路由带 StripPrefix=1")
    void everyRouteHasPathPredicateAndStripPrefix() throws Exception {
        String yml = readGatewayApplicationYml();
        // 按 "- id:" 切分路由块
        String[] blocks = yml.split("- id:");
        assertTrue(blocks.length > 1, "application.yml 中未解析到任何网关路由（- id:）");

        List<String> paths = new ArrayList<>();
        for (int i = 1; i < blocks.length; i++) {
            String block = blocks[i];
            String id = block.split("\\R", 2)[0].trim();
            List<String> blockPaths = extractPaths(block);
            assertTrue(!blockPaths.isEmpty(), "路由 [" + id + "] 缺少 Path 断言");
            paths.addAll(blockPaths);
            if (!"doc-system-service".equals(id)) {
                assertTrue(block.contains("StripPrefix=1"),
                        "路由 [" + id + "] 缺少 StripPrefix=1（下游路径与 Base 控制器对不上会全 404）");
            }
        }

        for (String required : REQUIRED_ROUTE_PREFIXES) {
            boolean found = paths.stream().anyMatch(p -> p.contains(required)
                    || required.contains(p.replace("*", "")));
            assertTrue(found, "网关缺路由前缀 [" + required + "]——删路由请同步改白名单与本测试");
        }
    }

    @Test
    @DisplayName("鉴权白名单：关键路径放行 + COMMON 项均为未去前缀的 /api/ URI")
    void whitelistCoversCriticalPaths() throws Exception {
        List<String> common = readStaticStringList(AuthGlobalFilter.class, "AUTH_EXCLUDE_COMMON");
        List<String> devOnly = readStaticStringList(AuthGlobalFilter.class, "AUTH_EXCLUDE_DEV_ONLY");
        assertTrue(!common.isEmpty(), "AUTH_EXCLUDE_COMMON 为空");
        assertTrue(!devOnly.isEmpty(), "AUTH_EXCLUDE_DEV_ONLY 为空");

        // COMMON 白名单必须是未去前缀 URI：全部以 /api/ 开头
        List<String> badPrefix = new ArrayList<>();
        for (String pattern : common) {
            if (!pattern.startsWith("/api/")) {
                badPrefix.add(pattern);
            }
        }
        assertTrue(badPrefix.isEmpty(),
                "COMMON 白名单必须是未去前缀原始 URI（/api/ 开头），否则 Filter 在 StripPrefix 前拿不到该路径: " + badPrefix);

        List<String> all = new ArrayList<>(common);
        all.addAll(devOnly);
        for (Map.Entry<String, String> entry : REQUIRED_WHITELIST_SAMPLES.entrySet()) {
            String sample = entry.getKey();
            boolean matched = all.stream().anyMatch(p -> MATCHER.match(p, sample));
            assertTrue(matched, "白名单未放行 [" + sample + "]：" + entry.getValue());
        }
    }

    @Test
    @DisplayName("存活探针：/actuator/health 任何环境都放行（编排器健康检查无 token）")
    void healthProbeExcludedInAllProfiles() throws Exception {
        List<String> health = readStaticStringList(AuthGlobalFilter.class, "AUTH_EXCLUDE_HEALTH");
        assertTrue(!health.isEmpty(), "AUTH_EXCLUDE_HEALTH 为空：compose/k8s 健康检查将被 401 误判不健康");
        for (String sample : List.of("/actuator/health", "/actuator/health/readiness")) {
            boolean matched = health.stream().anyMatch(p -> MATCHER.match(p, sample));
            assertTrue(matched, "存活探针未放行 [" + sample + "]：探针无 token，被拦则实例被误判不健康");
        }
    }

    private static String readGatewayApplicationYml() throws Exception {
        Path yml = Paths.get("src/main/resources/application.yml");
        if (!Files.exists(yml)) {
            fail("找不到网关 application.yml（测试工作目录应为 jffast-cloud-gateway 模块根）: "
                    + yml.toAbsolutePath());
        }
        return Files.readString(yml);
    }

    private static List<String> extractPaths(String routeBlock) {
        List<String> paths = new ArrayList<>();
        Matcher m = Pattern.compile("Path=([^\\s,}]+)").matcher(routeBlock);
        while (m.find()) {
            paths.add(m.group(1));
        }
        return paths;
    }

    @SuppressWarnings("unchecked")
    private static List<String> readStaticStringList(Class<?> clazz, String fieldName) throws Exception {
        Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        return (List<String>) field.get(null);
    }
}
