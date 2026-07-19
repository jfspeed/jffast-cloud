package io.github.jpfast.system.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import io.github.jpfast.common.data.base.BaseService;
import io.github.jpfast.common.core.util.page.PageReq;
import io.github.jpfast.common.core.util.page.PageRes;
import io.github.jpfast.common.data.util.page.PageUtil;
import io.github.jpfast.system.entity.NotificationStatRes;
import io.github.jpfast.system.entity.NotificationStatVO;
import io.github.jpfast.system.entity.SysNotification;
import io.github.jpfast.system.entity.SysNotificationRecord;
import io.github.jpfast.system.entity.SysUser;
import io.github.jpfast.system.entity.UserNotificationVO;
import io.github.jpfast.system.mapper.SysNotificationMapper;
import io.github.jpfast.system.mapper.SysNotificationRecordMapper;
import io.github.jpfast.system.mapper.SysUserMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Service
@ConditionalOnProperty(name = "jpfast.system.notification.enabled", havingValue = "true")
public class SysNotificationRecordService extends BaseService<SysNotificationRecordMapper, SysNotificationRecord> {

    @Autowired
    private SysNotificationMapper sysNotificationMapper;

    @Autowired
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
        LambdaQueryWrapper<SysNotificationRecord> recordQuery = new LambdaQueryWrapper<>();
        recordQuery.eq(SysNotificationRecord::getUserId, userId);
        if (isRead != null) {
            recordQuery.eq(SysNotificationRecord::getIsRead, isRead);
        }
        recordQuery.orderByDesc(SysNotificationRecord::getCreateTime);
        List<SysNotificationRecord> records = baseMapper.selectList(recordQuery);

        if (records.isEmpty()) {
            return new PageRes<>(0L, 0L, List.of());
        }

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

        int total = voList.size();
        int fromIndex = (pageReq.getPageNo() - 1) * pageReq.getPageSize();
        int toIndex = Math.min(fromIndex + pageReq.getPageSize(), total);
        List<UserNotificationVO> pageList = fromIndex < total ? voList.subList(fromIndex, toIndex) : List.of();
        long pages = (total + pageReq.getPageSize() - 1) / pageReq.getPageSize();

        return new PageRes<>((long) total, pages, pageList);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        LambdaQueryWrapper<SysNotificationRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotificationRecord::getNotificationId, notificationId);
        queryWrapper.eq(SysNotificationRecord::getUserId, userId);
        SysNotificationRecord record = baseMapper.selectOne(queryWrapper);

        if (record == null) {
            record = new SysNotificationRecord();
            record.setNotificationId(notificationId);
            record.setUserId(userId);
            record.setIsRead(1);
            record.setReadTime(LocalDateTime.now());
            baseMapper.insert(record);
        } else {
            record.setIsRead(1);
            record.setReadTime(LocalDateTime.now());
            baseMapper.updateById(record);
        }
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        LambdaQueryWrapper<SysNotificationRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotificationRecord::getUserId, userId);
        queryWrapper.eq(SysNotificationRecord::getIsRead, 0);
        List<SysNotificationRecord> records = baseMapper.selectList(queryWrapper);

        for (SysNotificationRecord record : records) {
            record.setIsRead(1);
            record.setReadTime(LocalDateTime.now());
            baseMapper.updateById(record);
        }
    }

    public NotificationStatRes getNotificationStats(Long notificationId, String userName, Integer isRead, PageReq pageReq) {
        LambdaQueryWrapper<SysNotificationRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotificationRecord::getNotificationId, notificationId);

        List<SysNotificationRecord> allRecords = baseMapper.selectList(queryWrapper);

        if (allRecords.isEmpty()) {
            return new NotificationStatRes(0L, 0L, List.of(), 0L, 0L);
        }

        List<Long> userIds = allRecords.stream()
                .map(SysNotificationRecord::getUserId)
                .distinct()
                .collect(Collectors.toList());

        List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
        java.util.Map<Long, SysUser> userMap = users.stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u));

        List<NotificationStatVO> voList = allRecords.stream().map(record -> {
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

        long readCount = voList.stream().filter(vo -> vo.getIsRead() == 1).count();
        long unreadCount = voList.stream().filter(vo -> vo.getIsRead() == 0).count();

        int total = voList.size();
        int fromIndex = (pageReq.getPageNo() - 1) * pageReq.getPageSize();
        int toIndex = Math.min(fromIndex + pageReq.getPageSize(), total);
        List<NotificationStatVO> pageList = fromIndex < total ? voList.subList(fromIndex, toIndex) : List.of();
        long pages = (total + pageReq.getPageSize() - 1) / pageReq.getPageSize();

        return new NotificationStatRes((long) total, pages, pageList, readCount, unreadCount);
    }

    @Transactional
    public void deleteByNotificationId(Long notificationId) {
        LambdaQueryWrapper<SysNotificationRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysNotificationRecord::getNotificationId, notificationId);
        baseMapper.delete(queryWrapper);
    }
}