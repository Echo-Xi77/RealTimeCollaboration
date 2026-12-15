package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.collab.common.BizException;
import com.example.collab.common.PageVO;
import com.example.collab.entity.NotificationEntity;
import com.example.collab.mapper.NotificationMapper;
import com.example.collab.service.NotificationService;
import com.example.collab.vo.NotificationVO;
import org.springframework.stereotype.Service;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationMapper mapper;

    public NotificationServiceImpl(NotificationMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageVO<NotificationVO> list(Long userId, Boolean unread, long pageNum, long pageSize) {
        LambdaQueryWrapper<NotificationEntity> query = new LambdaQueryWrapper<NotificationEntity>()
                .eq(NotificationEntity::getUserId, userId)
                .eq(unread != null, NotificationEntity::getIsRead, Boolean.TRUE.equals(unread) ? 0 : 1)
                .orderByDesc(NotificationEntity::getId);
        Page<NotificationEntity> page = mapper.selectPage(new Page<>(pageNum, pageSize), query);
        return new PageVO<>(page.getRecords().stream().map(item -> new NotificationVO(item.getId(),
                item.getType(), item.getTitle(), item.getContent(), item.getRefId(), item.getIsRead(),
                item.getCreateTime())).toList(), page.getTotal());
    }

    @Override
    public long unreadCount(Long userId) {
        return mapper.selectCount(new LambdaQueryWrapper<NotificationEntity>()
                .eq(NotificationEntity::getUserId, userId)
                .eq(NotificationEntity::getIsRead, 0));
    }

    @Override
    public void read(Long userId, Long id) {
        NotificationEntity notification = mapper.selectById(id);
        if (notification == null || !notification.getUserId().equals(userId)) {
            throw new BizException(404, "通知不存在");
        }
        mapper.update(null, new LambdaUpdateWrapper<NotificationEntity>()
                .eq(NotificationEntity::getId, id).eq(NotificationEntity::getUserId, userId)
                .set(NotificationEntity::getIsRead, 1));
    }

    @Override
    public void readAll(Long userId) {
        mapper.update(null, new LambdaUpdateWrapper<NotificationEntity>()
                .eq(NotificationEntity::getUserId, userId).eq(NotificationEntity::getIsRead, 0)
                .set(NotificationEntity::getIsRead, 1));
    }
}
