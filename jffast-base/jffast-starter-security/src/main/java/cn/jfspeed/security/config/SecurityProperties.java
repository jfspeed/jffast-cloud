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
package cn.jfspeed.security.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 安全模块配置属性。
 * <p>
 * {@code auth-excludes} 为业务方追加的免登录白名单（登录校验拦截器 excludePathPatterns）。
 * 框架内置白名单只保留基础设施路径；业务/扩展模块自身的免登录端点（如 OAuth2 授权流程、
 * 开放接口前缀等）应通过本配置显式声明，谁启用谁放行，避免框架层预置宽泛的匿名前缀。
 * <p>
 * 注意：配置进白名单的路径即跳过登录校验，必须由业务侧自行保证鉴权
 * （如独立拦截器、注解校验），否则为匿名访问。
 *
 * @author jffast
 */
@Data
@ConfigurationProperties(prefix = "jffast.security")
public class SecurityProperties {

    /** 追加的免登录路径（Ant 风格），如 /oauth2/client/authorize/** */
    private List<String> authExcludes = new ArrayList<>();

    /**
     * Sa-Token session 中存储的业务对象类型白名单（全限定类名）。
     * <p>
     * Sa-Token 1.46.0 起，JSON 多态反序列化（Jackson DefaultTyping）受全局类型白名单约束
     * （{@link cn.dev33.satoken.strategy.SaJsonStrategy}，修复 DefaultTyping RCE）。
     * 登录时写入 session 的业务实体（如用户/角色对象）必须在启动时注册，
     * 否则读取 session 时反序列化被拒，表现为「已登录但取不到用户」。
     * 各应用按自身 session 实际存储的类型配置，禁止注册 Object.class（等于全开）。
     */
    private List<String> saJsonAllowTypes = new ArrayList<>();
}
