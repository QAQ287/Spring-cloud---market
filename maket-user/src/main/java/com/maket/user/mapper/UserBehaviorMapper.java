package com.maket.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.user.entity.UserBehavior;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface UserBehaviorMapper extends BaseMapper<UserBehavior> {

    @Select("SELECT behavior_type, COUNT(*) as count FROM t_user_behavior WHERE behavior_time >= #{startTime} GROUP BY behavior_type")
    List<Map<String, Object>> countByBehaviorType(LocalDateTime startTime);

    @Select("SELECT target_id, target_type, COUNT(*) as count FROM t_user_behavior WHERE behavior_type = 0 AND behavior_time >= #{startTime} GROUP BY target_id, target_type ORDER BY count DESC LIMIT 10")
    List<Map<String, Object>> getTopViewed(LocalDateTime startTime);

    @Select("SELECT DATE(behavior_time) as date, COUNT(DISTINCT user_id) as uv, COUNT(*) as pv FROM t_user_behavior WHERE behavior_time >= #{startTime} GROUP BY DATE(behavior_time) ORDER BY date")
    List<Map<String, Object>> getDailyTraffic(LocalDateTime startTime);

    @Select("SELECT COUNT(DISTINCT user_id) FROM t_user_behavior WHERE behavior_time >= #{startTime}")
    long countUV(LocalDateTime startTime);

    @Select("SELECT COUNT(*) FROM t_user_behavior WHERE behavior_time >= #{startTime}")
    long countPV(LocalDateTime startTime);

    default List<UserBehavior> selectByUserId(Long userId) {
        return selectList(new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .orderByDesc(UserBehavior::getBehaviorTime));
    }
}