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

import cn.jfspeed.common.core.enums.AuthErrorCode;
import cn.jfspeed.common.core.exception.BusinessException;
import cn.jfspeed.common.security.domain.dto.LoginUser;
import cn.jfspeed.common.security.util.LoginUtil;
import cn.jfspeed.mybatis.config.DataScopeContext;
import cn.jfspeed.system.entity.SysDict;
import cn.jfspeed.system.mapper.SysDictMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

/**
 * Cloud 版字典的租户边界：**读侧过滤 + 写侧归属校验**（两件事，勿只按名字理解成读侧）。
 *
 * <p><b>职责一：读侧按租户过滤。</b>Cloud 没有 {@code TenantLineInnerInterceptor} /
 * {@code TenantContext}（审计 P2-2），但 {@code SysDictService} 的缓存键已按 {@code tenant_id}
 * 分桶。结果是「键上做了隔离、SQL 上没有」：平台租户的键里会写进其它租户的字典项，反过来也一样。
 * 本切面把当前租户拼成 SQL 片段，复用 {@link DataScopeContext} + {@code DataScopeInnerInterceptor}
 * 注入 {@code SysDictService} 里的每一条 SELECT，使缓存未命中时的回源查询真正按租户过滤
 * （缓存命中路径受同一份缓存键约束，两条路径都过同一个租户口径）。</p>
 *
 * <p><b>职责二：写侧按主键校验归属。</b>{@code updateById} / {@code removeById} 是按主键定位的
 * UPDATE / DELETE——主键来自请求，跨租户可以直接改到别家的字典行，读侧片段对它们无效。
 * 因此这两个方法在执行前先查该行归属：本租户行才可改，平台行
 * （{@code tenant_id IS NULL OR = 0}）只有平台身份能改，其余一律 403；按 id 更新**不改写
 * {@code tenant_id}**（把实体字段固定成行原值，防止请求体传 {@code null} 把租户行“提拔”成平台行）；
 * 行不存在时保持原语义（影响 0 行），不误报 403。归属查询必须**绕过**租户片段
 * （否则跨租户行会被过滤成「不存在」，错判成 404 语义），故查询期间临时置空上下文。</p>
 *
 * <p><b>职责边界</b>：只覆盖 {@code SysDictService} 一个门面，不替代全局租户拦截器；
 * 其它服务（如 {@code SysConfigService}）的跨租户读写仍是独立缺口，不在本类范围。</p>
 *
 * <p><b>为什么放在 cloud 自有模块</b>：本类所在模块不属于 {@code jffast-base/} 上游代码，
 * 无需改动上游；等上游补齐真正的租户拦截器（读侧）与按 id 写前校验（写侧）后，本切面可整体删除。</p>
 *
 * @author jffast
 */
@Aspect
@Component
public class CloudDictTenantScopeAspect {

    /** 无登录态 / tenant_id 为 0 时归入平台桶，与 SysDictService#cacheKeyOf 的口径一致。 */
    private static final String PLATFORM_SCOPE = "(tenant_id IS NULL OR tenant_id = 0)";

    private final SysDictMapper dictMapper;

    public CloudDictTenantScopeAspect(SysDictMapper dictMapper) {
        this.dictMapper = dictMapper;
    }

    @Around("execution(* cn.jfspeed.system.service.SysDictService.*(..))")
    public Object applyTenantScope(ProceedingJoinPoint pjp) throws Throwable {
        String previous = DataScopeContext.get();
        try {
            guardWriteOwnership(pjp);
            DataScopeContext.set(tenantScope());
            return pjp.proceed();
        } finally {
            if (previous == null) {
                DataScopeContext.clear();
            } else {
                DataScopeContext.set(previous);
            }
        }
    }

    /**
     * 当前请求的租户过滤片段。
     *
     * <p>{@code tenant_id} 是数值列，这里只拼接 Long 的十进制形式，不接受外部字符串。
     * 无登录态时退到平台桶：字典下拉在登录后才会被调用，后台异步线程没有租户上下文时
     * 也不应看到任何租户 2 的数据，但保留平台基础字典可用（与缓存键 NO_TENANT_SCOPE 一致）。
     */
    static String tenantScope() {
        LoginUser user = LoginUtil.getLoginUser();
        Long tenantId = user == null ? null : user.getTenantId();
        if (tenantId == null || tenantId <= 0L) {
            return PLATFORM_SCOPE;
        }
        return "tenant_id = " + tenantId;
    }

    /**
     * 按主键写（改 / 删）之前校验行归属。
     *
     * <p>按 id 更新**不改写 {@code tenant_id}**：把实体上的租户字段固定成该行原值，
     * 否则请求体传 {@code tenantId=null} 就把一条租户字典「提拔」成平台行，反过来对所有租户可见。
     * 行不存在时保持原语义（更新/删除影响 0 行），不误报 403。</p>
     */
    private void guardWriteOwnership(ProceedingJoinPoint pjp) {
        if (!(pjp.getSignature() instanceof MethodSignature signature) || pjp.getArgs().length != 1) {
            return;
        }
        Object arg = pjp.getArgs()[0];
        if ("updateById".equals(signature.getName()) && arg instanceof SysDict entity) {
            SysDict row = loadRowIgnoringTenantScope(entity.getId());
            if (row == null) {
                return;
            }
            verifyOwnership(row);
            entity.setTenantId(row.getTenantId());
            return;
        }
        if ("removeById".equals(signature.getName()) && arg instanceof java.io.Serializable id) {
            SysDict row = loadRowIgnoringTenantScope(id);
            if (row != null) {
                verifyOwnership(row);
            }
        }
    }

    /**
     * 绕过租户片段读原始行：跨租户的行若也被片段过滤掉，就只剩「不存在」一种结果，
     * 无法区分「没这条」与「不是你的」。
     */
    private SysDict loadRowIgnoringTenantScope(java.io.Serializable id) {
        if (id == null) {
            return null;
        }
        String outer = DataScopeContext.get();
        DataScopeContext.set(null);
        try {
            return dictMapper.selectById(id);
        } finally {
            DataScopeContext.set(outer);
        }
    }

    /**
     * 归属规则：平台行（{@code tenant_id IS NULL OR = 0}）只有平台身份能动；
     * 租户行只有同一租户能动，其余（含平台身份改租户行）一律 403。
     */
    static void verifyOwnership(SysDict row) {
        Long owner = row.getTenantId();
        Long session = sessionTenantId();
        boolean platformRow = owner == null || owner <= 0L;
        boolean platformIdentity = session == null || session <= 0L;
        if (platformRow) {
            if (!platformIdentity) {
                throw forbidden("平台字典行只有平台身份可以修改");
            }
            return;
        }
        if (!owner.equals(session)) {
            throw forbidden("无权修改其它租户的字典数据");
        }
    }

    private static Long sessionTenantId() {
        LoginUser user = LoginUtil.getLoginUser();
        return user == null ? null : user.getTenantId();
    }

    private static BusinessException forbidden(String message) {
        return new BusinessException(AuthErrorCode.FORBIDDEN.getCode(), message);
    }
}
