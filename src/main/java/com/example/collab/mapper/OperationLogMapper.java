package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.collab.entity.OperationLogEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLogEntity> {

    default OperationLogEntity selectByActionAndDetail(String action, String detail) {
        return selectOne(new LambdaQueryWrapper<OperationLogEntity>()
                .eq(OperationLogEntity::getAction, action)
                .eq(OperationLogEntity::getDetail, detail)
                .last("LIMIT 1"));
    }
}
