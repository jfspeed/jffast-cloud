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

import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import cn.jfspeed.common.data.base.BaseService;
import cn.jfspeed.system.entity.SysSafe;
import cn.jfspeed.system.mapper.SysSafeMapper;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;


/**
 * @author jffast
 */
@Service
public class SysSafeService extends BaseService<SysSafeMapper, SysSafe> {

    /**
     * 设置密码是否过了有效*
     */
    public void getPwdCycle(Map<String,Object> map, LocalDateTime updatePwdTime){
        SysSafe safe = baseMapper.selectList(Wrappers.emptyWrapper()).get(0);
        //获取密码更改周期
        Integer pwdCycle = safe.getPwdCycle();
        //密码有效期，转为天数
        if (updatePwdTime != null){
            Duration between = LocalDateTimeUtil.between(LocalDateTime.now(), updatePwdTime);
            //密码是否过了有效*
            map.put("pwdCycle",false);
            if (pwdCycle!=0 && between.toDays()>=pwdCycle){
                map.put("pwdCycle",true);
            }
        }else {
            map.put("pwdCycle",true);
        }
        map.put("idleTimeSetting",safe.getIdleTimeSetting());
    }

}
