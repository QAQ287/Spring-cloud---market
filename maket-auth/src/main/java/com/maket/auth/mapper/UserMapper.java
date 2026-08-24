package com.maket.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.auth.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT gender, COUNT(*) as count FROM t_user WHERE deleted = 0 GROUP BY gender")
    List<Map<String, Object>> getGenderDistribution();

    @Select("SELECT level, COUNT(*) as count FROM t_user WHERE deleted = 0 GROUP BY level")
    List<Map<String, Object>> getLevelDistribution();

    /**
     * 近N天每日新增用户趋势（普通用户 user_type=0）
     * 返回每行：date, count
     */
    @Select("SELECT DATE(create_time) AS date, COUNT(*) AS count " +
            "FROM t_user WHERE deleted = 0 AND user_type = 0 " +
            "AND create_time >= #{startTime} AND create_time <= #{endTime} " +
            "GROUP BY DATE(create_time) ORDER BY date")
    List<Map<String, Object>> dailyNewUsers(@org.apache.ibatis.annotations.Param("startTime") java.time.LocalDateTime startTime,
                                            @org.apache.ibatis.annotations.Param("endTime") java.time.LocalDateTime endTime);
}
