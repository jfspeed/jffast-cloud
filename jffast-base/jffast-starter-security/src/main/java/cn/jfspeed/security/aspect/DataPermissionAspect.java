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
package cn.jfspeed.security.aspect;

import cn.hutool.core.util.StrUtil;
import cn.jfspeed.mybatis.config.DataScopeContext;
import cn.jfspeed.common.core.base.BaseConstant;
import cn.jfspeed.common.security.domain.dto.LoginUser;
import cn.jfspeed.common.security.util.LoginUtil;
import cn.jfspeed.security.annotation.DataPermission;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

/**
 * @author jffast
 */
@Slf4j
@Aspect
public class DataPermissionAspect {

    @Around("@annotation(dataPermission)")
    public Object around(ProceedingJoinPoint point, DataPermission dataPermission) throws Throwable {
        try {
            String sqlFragment = buildDataScopeSql(dataPermission);
            if (StrUtil.isNotBlank(sqlFragment)) {
                DataScopeContext.set(sqlFragment);
                publishRequestAttribute(sqlFragment);
            }
            return point.proceed();
        } finally {
            DataScopeContext.clear();
        }
    }

    static void publishRequestAttribute(String sqlFragment) {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes instanceof ServletRequestAttributes servletRequestAttributes) {
            servletRequestAttributes.getRequest().setAttribute(DataScopeContext.REQUEST_ATTRIBUTE, sqlFragment);
        }
    }

    private String buildDataScopeSql(DataPermission dataPermission) {
        LoginUser user = LoginUtil.getLoginUser();
        if (user == null) {
            return null;
        }

        Map<String, Object> dataScope = user.getDataScope();
        if (dataScope == null || dataScope.isEmpty()) {
            return null;
        }

        String deptField = dataPermission.deptField();
        String userField = dataPermission.userField();
        boolean useId = dataPermission.useId();

        StringBuilder sql = new StringBuilder();

        if (StrUtil.isNotBlank(deptField)) {
            String safeField = sanitizeFieldName(deptField);
            if (useId) {
                appendDeptIdCondition(sql, safeField, dataScope);
            } else {
                appendDeptNameCondition(sql, safeField, dataScope);
            }
        }

        if (StrUtil.isNotBlank(userField)) {
            Object self = dataScope.get(BaseConstant.DATA_SCOPE_SELF);
            if (self != null) {
                if (sql.length() > 0) {
                    sql.append(" and ");
                }
                sql.append(String.format("%s = %s", sanitizeFieldName(userField), self));
            }
        }

        return sql.length() > 0 ? sql.toString() : null;
    }

    private void appendDeptIdCondition(StringBuilder sql, String deptField, Map<String, Object> dataScope) {
        Object customId = dataScope.get(BaseConstant.DATA_SCOPE_CUSTOM_ID);
        Object parentDeptId = dataScope.get(BaseConstant.DATA_SCOPE_DEPT_PARENT_ID);
        Object deptId = dataScope.get(BaseConstant.DATA_SCOPE_DEPT_ID);

        if (customId != null) {
            sql.append(String.format("(FIND_IN_SET(%s,'%s')", deptField, sanitizeIdValue(customId)));
            if (parentDeptId != null) {
                sql.append(String.format(" or FIND_IN_SET(%s,'%s')", deptField, sanitizeIdValue(parentDeptId)));
            } else if (deptId != null) {
                sql.append(String.format(" or %s = '%s'", deptField, sanitizeIdValue(deptId)));
            }
            sql.append(")");
        } else if (parentDeptId != null) {
            sql.append(String.format("FIND_IN_SET(%s,'%s')", deptField, sanitizeIdValue(parentDeptId)));
        } else if (deptId != null) {
            sql.append(String.format("%s = '%s'", deptField, sanitizeIdValue(deptId)));
        }
    }

    private void appendDeptNameCondition(StringBuilder sql, String deptField, Map<String, Object> dataScope) {
        Object customName = dataScope.get(BaseConstant.DATA_SCOPE_CUSTOM_NAME);
        Object parentDeptName = dataScope.get(BaseConstant.DATA_SCOPE_DEPT_PARENT_NAME);
        Object deptName = dataScope.get(BaseConstant.DATA_SCOPE_DEPT_NAME);

        if (customName != null) {
            sql.append(String.format("(FIND_IN_SET(%s,'%s')", deptField, sanitizeNameValue(customName)));
            if (parentDeptName != null) {
                sql.append(String.format(" or FIND_IN_SET(%s,'%s')", deptField, sanitizeNameValue(parentDeptName)));
            } else if (deptName != null) {
                sql.append(String.format(" or %s = '%s'", deptField, sanitizeNameValue(deptName)));
            }
            sql.append(")");
        } else if (parentDeptName != null) {
            sql.append(String.format("FIND_IN_SET(%s,'%s')", deptField, sanitizeNameValue(parentDeptName)));
        } else if (deptName != null) {
            sql.append(String.format("%s = '%s'", deptField, sanitizeNameValue(deptName)));
        }
    }

    private String sanitizeFieldName(String fieldName) {
        if (fieldName == null) {
            return null;
        }
        return fieldName.replaceAll("[^a-zA-Z0-9_.]", "");
    }

    private String sanitizeIdValue(Object value) {
        if (value == null) {
            return "";
        }
        return value.toString().replaceAll("[^0-9,]", "");
    }

    private String sanitizeNameValue(Object value) {
        if (value == null) {
            return "";
        }
        return value.toString().replace("'", "''");
    }
}
