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

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import cn.jfspeed.common.data.base.BaseService;
import cn.jfspeed.common.core.util.page.PageReq;
import cn.jfspeed.common.core.util.page.PageRes;
import cn.jfspeed.common.data.util.page.PageUtil;
import cn.jfspeed.system.entity.NotificationStatRes;
import cn.jfspeed.system.entity.NotificationStatVO;
import cn.jfspeed.system.entity.SysNotification;
import cn.jfspeed.system.entity.SysNotificationRecord;
import cn.jfspeed.system.entity.SysUser;
import cn.jfspeed.system.entity.UserNotificationVO;
import cn.jfspeed.system.mapper.SysNotificationMapper;
import cn.jfspeed.system.mapper.SysNotificationRecordMapper;
import cn.jfspeed.system.mapper.SysUserMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import jakarta.annotation.Resource;

/**
 * @author jffast
 */
@Service
@ConditionalOnProperty(name = "jffast.system.notification.enabled", havingValue = "true")
public class SysNotificationRecordService extends BaseService<SysNotificationRecordMapper, SysNotificationRecord> {

    @Resource
    private SysNotificationMapper sysNotificationMapper;

    @Resource
    private SysUserMapper sysUserMapper;

    public PageRes<SysNotificationRecord> page(SysNotificationRecord param, PageReq pageReq) {
        LambdaQueryWrapper<SysNotificationRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(param.getUserId() != null, SysNotificationRecord::getUserId, param.getUserId());
        queryWrapper.eq(param.getNotificationId() != null, SysNotificationRecord::getNotificationId, param.getNotificationId());
        queryWrapper.eq(param.getIsRead() != null, SysNotificationRecord::getIsRead, param.getIsRead());
        queryWrapper.orderByDesc(SysNotificationRecord::getCreateTime);
        return PageUtil.resultPageMp(baseMapper.selectPage(pageReq.getPage(), queryWrapper));
    }

    public long getUnreadCount(Long userId) {
        LambdaQueryWrapper<SysNotificationRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotificationRecord::getUserId, userId);
        queryWrapper.eq(SysNotificationRecord::getIsRead, 0);
        return baseMapper.selectCount(queryWrapper);
    }

    public List<UserNotificationVO> getUserNotifications(Long userId) {
        LambdaQueryWrapper<SysNotificationRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotificationRecord::getUserId, userId);
        queryWrapper.orderByDesc(SysNotificationRecord::getCreateTime);
        List<SysNotificationRecord> records = baseMapper.selectList(queryWrapper);

        if (records.isEmpty()) {
            return List.of();
        }

        List<Long> notificationIds = records.stream()
                .map(SysNotificationRecord::getNotificationId)
                .distinct()
                .collect(Collectors.toList());

        List<SysNotification> notifications = sysNotificationMapper.selectBatchIds(notificationIds);
        java.util.Map<Long, SysNotification> notificationMap = notifications.stream()
                .collect(Collectors.toMap(SysNotification::getId, n -> n));

        return records.stream().map(record -> {
            SysNotification notification = notificationMap.get(record.getNotificationId());
            if (notification == null) {
                return null;
            }
            UserNotificationVO vo = new UserNotificationVO();
            vo.setId(notification.getId());
            vo.setTitle(notification.getTitle());
            vo.setContent(notification.getContent());
            vo.setType(notification.getType());
            vo.setLevel(notification.getLevel());
            vo.setSender(notification.getSender());
            vo.setRecipientType(notification.getRecipientType());
            vo.setIsRead(record.getIsRead());
            vo.setSendTime(notification.getSendTime());
            vo.setCreateTime(record.getCreateTime());
            return vo;
        }).filter(vo -> vo != null).collect(Collectors.toList());
    }

    public PageRes<UserNotificationVO> getUserNotificationPage(Long userId, String title, Integer isRead, String type, PageReq pageReq) {
        // 1. 先分页查询记录
        LambdaQueryWrapper<SysNotificationRecord> recordQuery = new LambdaQueryWrapper<>();
        recordQuery.eq(SysNotificationRecord::getUserId, userId);
        if (isRead != null) {
            recordQuery.eq(SysNotificationRecord::getIsRead, isRead);
        }
        recordQuery.orderByDesc(SysNotificationRecord::getCreateTime);

        Page<SysNotificationRecord> recordPage = baseMapper.selectPage(pageReq.getPage(), recordQuery);
        if (recordPage.getTotal() == 0) {
            return new PageRes<>(0L, 0L, List.of());
        }

        List<SysNotificationRecord> records = recordPage.getRecords();
        if (records.isEmpty()) {
            return new PageRes<>(recordPage.getTotal(), 0L, List.of());
        }

        // 2. 查询关联的通知
        List<Long> notificationIds = records.stream()
                .map(SysNotificationRecord::getNotificationId)
                .distinct()
                .collect(Collectors.toList());

        LambdaQueryWrapper<SysNotification> notifQuery = new LambdaQueryWrapper<>();
        notifQuery.in(SysNotification::getId, notificationIds);
        if (title != null && !title.isBlank()) {
            notifQuery.like(SysNotification::getTitle, title);
        }
        if (type != null && !type.isBlank()) {
            notifQuery.eq(SysNotification::getType, type);
        }
        List<SysNotification> notifications = sysNotificationMapper.selectList(notifQuery);
        java.util.Map<Long, SysNotification> notificationMap = notifications.stream()
                .collect(Collectors.toMap(SysNotification::getId, n -> n));

        List<UserNotificationVO> voList = records.stream().map(record -> {
            SysNotification notification = notificationMap.get(record.getNotificationId());
            if (notification == null) {
                return null;
            }
            UserNotificationVO vo = new UserNotificationVO();
            vo.setId(notification.getId());
            vo.setTitle(notification.getTitle());
            vo.setContent(notification.getContent());
            vo.setType(notification.getType());
            vo.setLevel(notification.getLevel());
            vo.setSender(notification.getSender());
            vo.setRecipientType(notification.getRecipientType());
            vo.setIsRead(record.getIsRead());
            vo.setSendTime(notification.getSendTime());
            vo.setCreateTime(record.getCreateTime());
            return vo;
        }).filter(vo -> vo != null).collect(Collectors.toList());

        return new PageRes<>(recordPage.getTotal(), recordPage.getPages(), voList);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        LambdaQueryWrapper<SysNotificationRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotificationRecord::getNotificationId, notificationId);
        queryWrapper.eq(SysNotificationRecord::getUserId, userId);
        SysNotificationRecord record = baseMapper.selectOne(queryWrapper);

        if (record == null) {
            throw new cn.jfspeed.common.core.exception.BusinessException("通知记录不存在");
        }
        record.setIsRead(1);
        record.setReadTime(LocalDateTime.now());
        baseMapper.updateById(record);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        SysNotificationRecord update = new SysNotificationRecord();
        update.setIsRead(1);
        update.setReadTime(LocalDateTime.now());
        baseMapper.update(update, new LambdaQueryWrapper<SysNotificationRecord>()
                .eq(SysNotificationRecord::getUserId, userId)
                .eq(SysNotificationRecord::getIsRead, 0));
    }

    public NotificationStatRes getNotificationStats(Long notificationId, String userName, Integer isRead, PageReq pageReq) {
        // 1. 统计总数
        LambdaQueryWrapper<SysNotificationRecord> countQuery = new LambdaQueryWrapper<>();
        countQuery.eq(SysNotificationRecord::getNotificationId, notificationId);
        long total = baseMapper.selectCount(countQuery);

        if (total == 0) {
            return new NotificationStatRes(0L, 0L, List.of(), 0L, 0L);
        }

        // 2. 分页查询记录
        LambdaQueryWrapper<SysNotificationRecord> recordQuery = new LambdaQueryWrapper<>();
        recordQuery.eq(SysNotificationRecord::getNotificationId, notificationId);
        Page<SysNotificationRecord> recordPage = baseMapper.selectPage(pageReq.getPage(), recordQuery);
        List<SysNotificationRecord> records = recordPage.getRecords();

        // 3. 查询关联用户
        List<Long> userIds = records.stream()
                .map(SysNotificationRecord::getUserId)
                .distinct()
                .collect(Collectors.toList());

        List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
        java.util.Map<Long, SysUser> userMap = users.stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u));

        List<NotificationStatVO> voList = records.stream().map(record -> {
            SysUser user = userMap.get(record.getUserId());
            return new NotificationStatVO(
                    record.getId(),
                    record.getUserId(),
                    user != null ? user.getUserName() : null,
                    user != null ? user.getRealName() : null,
                    record.getIsRead(),
                    record.getReadTime()
            );
        }).collect(Collectors.toList());

        // 4. 过滤（内存过滤，因为是分页后的数据）
        if (userName != null && !userName.isBlank()) {
            voList = voList.stream()
                    .filter(vo -> (vo.getUserName() != null && vo.getUserName().contains(userName))
                            || (vo.getRealName() != null && vo.getRealName().contains(userName)))
                    .collect(Collectors.toList());
        }
        if (isRead != null) {
            voList = voList.stream()
                    .filter(vo -> vo.getIsRead().equals(isRead))
                    .collect(Collectors.toList());
        }

        // 5. 统计已读/未读（使用DB计数）
        long readCount = baseMapper.selectCount(new LambdaQueryWrapper<SysNotificationRecord>()
                .eq(SysNotificationRecord::getNotificationId, notificationId)
                .eq(SysNotificationRecord::getIsRead, 1));
        long unreadCount = total - readCount;

        return new NotificationStatRes(recordPage.getTotal(), recordPage.getPages(), voList, readCount, unreadCount);
    }

    @Transactional
    public void deleteByNotificationId(Long notificationId) {
        LambdaQueryWrapper<SysNotificationRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotificationRecord::getNotificationId, notificationId);
        baseMapper.delete(queryWrapper);
    }
}
