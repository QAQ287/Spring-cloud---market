package com.maket.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.user.entity.UserFavorite;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserFavoriteMapper extends BaseMapper<UserFavorite> {

    /**
     * 物理删除收藏记录（绕过软删除），避免唯一索引冲突
     */
    @Delete("DELETE FROM t_user_favorite WHERE user_id = #{userId} AND product_id = #{productId} AND type = #{type}")
    int physicalDelete(@Param("userId") Long userId, @Param("productId") Long productId, @Param("type") Integer type);
}
