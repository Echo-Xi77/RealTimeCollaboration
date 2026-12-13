package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.collab.common.PageVO;
import com.example.collab.entity.OperationLogEntity;
import com.example.collab.mapper.OperationLogMapper;
import com.example.collab.service.OperationLogService;
import com.example.collab.vo.OperationLogVO;
import org.springframework.stereotype.Service;

@Service
public class OperationLogServiceImpl implements OperationLogService {

    private final OperationLogMapper mapper;

    public OperationLogServiceImpl(OperationLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageVO<OperationLogVO> page(Long userId, long pageNum, long pageSize) {
        Page<OperationLogEntity> result = mapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<OperationLogEntity>()
                        .eq(userId != null, OperationLogEntity::getUserId, userId)
                        .orderByDesc(OperationLogEntity::getId));
        return new PageVO<>(result.getRecords().stream().map(log -> new OperationLogVO(
                log.getId(), log.getUserId(), log.getAction(), log.getDetail(), log.getIp(),
                log.getCreateTime())).toList(), result.getTotal());
    }
}
