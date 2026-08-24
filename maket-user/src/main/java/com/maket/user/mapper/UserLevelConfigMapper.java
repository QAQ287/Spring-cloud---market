package com.maket.user.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.user.entity.UserLevelConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserLevelConfigMapper extends BaseMapper<UserLevelConfig> {

    /**
     * 根据积分获取等级配置
     */
    @Select("SELECT * FROM t_user_level_config WHERE min_points <= #{points} AND max_points > #{points} AND status = 1 ORDER BY level DESC LIMIT 1")
    UserLevelConfig selectByPoints(Integer points);

    /**
     * 获取所有启用的等级配置
     */
    default List<UserLevelConfig> selectAllEnabled() {
        return selectList(new LambdaQueryWrapper<UserLevelConfig>()
                .eq(UserLevelConfig::getStatus, 1)
                .orderByAsc(UserLevelConfig::getLevel));
    }
}