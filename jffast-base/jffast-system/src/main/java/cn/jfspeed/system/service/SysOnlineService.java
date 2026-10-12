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
package cn.jfspeed.system.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.jfspeed.system.domain.vo.SysOnlineVO;
import cn.jfspeed.system.entity.SysUser;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 在线用户 服务
 *
 * @author jffast
 */
@Service
public class SysOnlineService {

    /**
     * 查询全部在线用户（token 去重，按登录时间倒序）
     */
    public List<SysOnlineVO> onlineList() {
        List<String> tokenList = StpUtil.searchTokenValue("", 0, -1, false);
        if (CollUtil.isEmpty(tokenList)) {
            return List.of();
        }
        List<SysOnlineVO> list = new ArrayList<>();
        for (String token : tokenList) {
            Object loginIdObj = StpUtil.getLoginIdByToken(token);
            if (loginIdObj == null) {
                continue;
            }
            SysOnlineVO vo = new SysOnlineVO();
            vo.setLoginId(Long.valueOf(loginIdObj.toString()));
            Object userObj;
            try {
                userObj = StpUtil.getSessionByLoginId(loginIdObj).get("user");
            } catch (Exception e) {
                continue;
            }
            if (userObj instanceof SysUser user) {
                vo.setUserId(user.getId());
                vo.setUserName(user.getUserName());
                vo.setNickName(user.getNickName());
                vo.setAvatar(user.getAvatar());
                vo.setTenantId(user.getTenantId());
                long createTime = StpUtil.getSessionByLoginId(loginIdObj).getCreateTime();
                vo.setLoginTime(DateUtil.formatDateTime(new Date(createTime)));
            }
            // 获取登录 IP
            try {
                String loginIp = StpUtil.getSessionByLoginId(loginIdObj).get("loginIp").toString();
                vo.setLoginIp(StrUtil.isNotBlank(loginIp) ? loginIp : "未知");
            } catch (Exception e) {
                vo.setLoginIp("未知");
            }
            list.add(vo);
        }
        return list;
    }

    /**
     * 强制下线指定登录账号
     */
    public void kick(Long loginId) {
        StpUtil.kickout(loginId);
    }

    /**
     * 批量强制下线
     */
    public void kickBatch(List<Long> loginIds) {
        for (Long loginId : loginIds) {
            StpUtil.kickout(loginId);
        }
    }
}
