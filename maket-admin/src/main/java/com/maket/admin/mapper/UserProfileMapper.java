package com.maket.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.admin.entity.UserProfile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {

    @Select("SELECT gender, COUNT(*) as count FROM t_user_profile WHERE deleted = 0 GROUP BY gender")
    List<Map<String, Object>> getGenderDistribution();

    @Select("SELECT age_group, COUNT(*) as count FROM t_user_profile WHERE deleted = 0 GROUP BY age_group")
    List<Map<String, Object>> getAgeDistribution();

    @Select("SELECT level, COUNT(*) as count FROM t_user_profile WHERE deleted = 0 GROUP BY level")
    List<Map<String, Object>> getLevelDistribution();

    @Select("SELECT region, COUNT(*) as count FROM t_user_profile WHERE deleted = 0 GROUP BY region ORDER BY count DESC LIMIT 10")
    List<Map<String, Object>> getRegionTop10();

    @Select("SELECT channel, COUNT(*) as count FROM t_user_profile WHERE deleted = 0 GROUP BY channel")
    List<Map<String, Object>> getChannelDistribution();
}