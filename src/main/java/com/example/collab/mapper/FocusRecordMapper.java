package com.example.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.collab.entity.FocusRecordEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface FocusRecordMapper extends BaseMapper<FocusRecordEntity> {

    @Select("SELECT COALESCE(SUM(TIMESTAMPDIFF(SECOND, GREATEST(start_time, CURRENT_DATE), "
            + "LEAST(COALESCE(end_time, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP))), 0) "
            + "FROM focus_record WHERE user_id = #{userId} AND deleted = 0 "
            + "AND start_time < CURRENT_TIMESTAMP AND (end_time IS NULL OR end_time > CURRENT_DATE)")
    long todaySeconds(@Param("userId") Long userId);

    @Select("""
            SELECT COALESCE(SUM(GREATEST(0, LEAST(duration_sec,
                      COALESCE(plan_minutes * 60, duration_sec)))), 0)
            FROM focus_record
            WHERE user_id = #{userId} AND deleted = 0 AND end_time IS NOT NULL
            """)
    long earnedSeconds(@Param("userId") Long userId);
}
