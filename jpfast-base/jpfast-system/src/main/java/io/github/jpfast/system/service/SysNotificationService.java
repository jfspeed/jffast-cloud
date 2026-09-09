package io.github.jpfast.system.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.json.JSONUtil;
import io.github.jpfast.common.data.base.BaseService;
import io.github.jpfast.common.core.exception.BusinessException;
import io.github.jpfast.common.security.util.LoginUtil;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.data.util.page.PageUtil;
import io.github.jpfast.system.entity.SysNotification;
import io.github.jpfast.system.entity.SysNotificationRecord;
import io.github.jpfast.system.entity.SysUser;
import io.github.jpfast.system.entity.SysUserDept;
import io.github.jpfast.system.entity.SysUserRole;
import io.github.jpfast.system.mapper.SysNotificationMapper;
import io.github.jpfast.system.mapper.SysUserDeptMapper;
import io.github.jpfast.system.mapper.SysUserMapper;
import io.github.jpfast.system.mapper.SysUserRoleMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.lang.reflect.Method;

@Slf4j
@Service
@ConditionalOnProperty(name = "jpfast.system.notification.enabled", havingValue = "true")
public class SysNotificationService extends BaseService<SysNotificationMapper, SysNotification> {

    /**
     * 启动期反射自检缓存的句柄。若 WebSocketService 在类路径上但 sendToAll(String) 签名不匹配，
     * 应用启动时即失败（fail-fast），避免运行到发通知时才 NoSuchMethodException 被吞掉。
     */
    private volatile Class<?> webSocketServiceClass;
    private volatile Method sendToAllMethod;
    private volatile boolean webSocketAvailable;

    @PostConstruct
    public void init() {
        try {
            Class<?> clazz = Class.forName("io.github.jpfast.biz.websocket.service.WebSocketService");
            this.webSocketServiceClass = clazz;
            this.sendToAllMethod = clazz.getMethod("sendToAll", String.class);
            this.webSocketAvailable = true;
            log.info("SysNotificationService 反射自检通过：WebSocketService.sendToAll(String) 签名匹配");
        } catch (ClassNotFoundException e) {
            log.debug("WebSocketService 不在类路径，WebSocket 通知将跳过");
            this.webSocketAvailable = false;
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(
                    "通知服务反射自检失败：WebSocketService.sendToAll(String) 方法签名不匹配，请检查"
                            + " io.github.jpfast.biz.websocket.service.WebSocketService。", e);
        }
    }

    @Autowired
    private SysNotificationRecordService sysNotificationRecordService;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private SysUserRoleMapper sysUserRoleMapper;

    @Autowired
    private SysUserDeptMapper sysUserDeptMapper;

    public PageRes<SysNotification> page(SysNotification param, PageReq pageReq) {
        LambdaQueryWrapper<SysNotification> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(param.getTitle()), SysNotification::getTitle, param.getTitle());
        queryWrapper.eq(StrUtil.isNotBlank(param.getType()), SysNotification::getType, param.getType());
        queryWrapper.eq(StrUtil.isNotBlank(param.getLevel()), SysNotification::getLevel, param.getLevel());
        queryWrapper.eq(StrUtil.isNotBlank(param.getRecipientType()), SysNotification::getRecipientType, param.getRecipientType());
        queryWrapper.eq(param.getStatus() != null, SysNotification::getStatus, param.getStatus());
        queryWrapper.orderByDesc(SysNotification::getCreateTime);
        return PageUtil.resultPageMp(baseMapper.selectPage(pageReq.getPage(), queryWrapper));
    }

    @Transactional
    public void sendNotification(SysNotification notification) {
        String sender = LoginUtil.getLoginUserName();

        SysNotification existing = null;
        if (notification.getId() != null) {
            existing = baseMapper.selectById(notification.getId());
        }

        if (existing != null) {
            if (existing.getStatus() != null && existing.getStatus() == 1) {
                throw new BusinessException("该通知已发送，不能重复发送");
            }
            existing.setSender(sender);
            existing.setRecipientType(notification.getRecipientType());
            existing.setRecipientIds(notification.getRecipientIds());
            existing.setStatus(1);
            existing.setSendTime(LocalDateTime.now());
            baseMapper.updateById(existing);
            notification = existing;
        } else {
            notification.setSender(sender);
            notification.setStatus(1);
            notification.setSendTime(LocalDateTime.now());
            baseMapper.insert(notification);
        }

        List<SysUser> users = getRecipientUsers(notification);
        for (SysUser user : users) {
            SysNotificationRecord record = new SysNotificationRecord();
            record.setNotificationId(notification.getId());
            record.setUserId(user.getId());
            record.setIsRead(0);
            sysNotificationRecordService.save(record);
        }

        sendWebSocketMessage(notification);
    }

    private void sendWebSocketMessage(SysNotification notification) {
        if (!webSocketAvailable || webSocketServiceClass == null || sendToAllMethod == null) {
            return;
        }
        try {
            Object webSocketService = SpringUtil.getBean(webSocketServiceClass);
            Map<String, Object> msg = new HashMap<>();
            msg.put("type", "notification");
            msg.put("data", notification);
            sendToAllMethod.invoke(webSocketService, JSONUtil.toJsonStr(msg));
        } catch (Exception e) {
            log.warn("发送WebSocket通知失败", e);
        }
    }

    private List<SysUser> getRecipientUsers(SysNotification notification) {
        String recipientType = notification.getRecipientType();
        if (StrUtil.isBlank(recipientType) || "all".equals(recipientType)) {
            return sysUserMapper.selectList(new LambdaQueryWrapper<>());
        }

        String recipientIds = notification.getRecipientIds();
        if (StrUtil.isBlank(recipientIds)) {
            return List.of();
        }

        Set<Long> idSet = Arrays.stream(recipientIds.split(","))
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .map(Long::valueOf)
                .collect(Collectors.toSet());

        if (idSet.isEmpty()) {
            return List.of();
        }

        Set<Long> userIds;
        switch (recipientType) {
            case "role":
                List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                        new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getRoleId, idSet));
                userIds = userRoles.stream().map(SysUserRole::getUserId).collect(Collectors.toSet());
                break;
            case "dept":
                List<SysUserDept> userDepts = sysUserDeptMapper.selectList(
                        new LambdaQueryWrapper<SysUserDept>().in(SysUserDept::getDeptId, idSet));
                userIds = userDepts.stream().map(SysUserDept::getUserId).collect(Collectors.toSet());
                break;
            case "user":
                userIds = idSet;
                break;
            default:
                return List.of();
        }

        if (userIds.isEmpty()) {
            return List.of();
        }

        return sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>().in(SysUser::getId, userIds));
    }

    public SysNotification copyNotification(Long id) {
        SysNotification source = baseMapper.selectById(id);
        if (source == null) {
            throw new BusinessException("通知不存在");
        }
        SysNotification copy = new SysNotification();
        copy.setTitle(source.getTitle() + " - 副本");
        copy.setContent(source.getContent());
        copy.setType(source.getType());
        copy.setLevel(source.getLevel());
        copy.setRecipientType(source.getRecipientType());
        copy.setRecipientIds(source.getRecipientIds());
        copy.setStatus(0);
        baseMapper.insert(copy);
        return copy;
    }
}
