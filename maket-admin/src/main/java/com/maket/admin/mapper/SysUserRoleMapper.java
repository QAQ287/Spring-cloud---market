package com.maket.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.admin.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {

    /**
     * 查询用户的所有角色 key（用于登录时注入 Sa-Token）
     */
    @Select({
        "SELECT r.role_key FROM t_sys_role r",
        "INNER JOIN t_sys_user_role ur ON ur.role_id = r.id",
        "WHERE ur.deleted = 0 AND r.deleted = 0 AND r.status = 1",
        "AND ur.user_id = #{userId}"
    })
    List<String> selectRoleKeysByUserId(@Param("userId") Long userId);

    /**
     * 查询用户的所有角色 ID
     */
    @Select({
        "SELECT r.id FROM t_sys_role r",
        "INNER JOIN t_sys_user_role ur ON ur.role_id = r.id",
        "WHERE ur.deleted = 0 AND r.deleted = 0 AND r.status = 1",
        "AND ur.user_id = #{userId}"
    })
    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);
}
