package io.github.jpfast.flowable.resolver;

import java.util.List;

/**
 * 审批人解析器 SPI。
 * <p>
 * Starter 不依赖 jpfast-system（避免循环依赖），由业务模块（jpfast-flow）提供实现，
 * 将 user/role/dept 类型的审批人配置解析为实际用户 ID 列表。
 * <p>
 * 实现类需注册为 Spring Bean，{@code AssigneeTaskListener} 会自动注入。
 * 若容器中无此 Bean，则只支持 {@code initiator} 类型审批人。
 *
 * @author jpfast
 */
public interface AssigneeResolver {

    /**
     * 根据类型和配置值解析出实际审批人用户 ID 列表。
     *
     * @param type  审批人类型：user/role/dept（initiator 由 Listener 直接处理，不走此接口）
     * @param value 审批人值（用户ID/角色key/部门ID，多个用逗号分隔）
     * @return 用户 ID 列表（去重），无匹配返回空列表
     */
    List<String> resolveUserIds(String type, String value);
}
