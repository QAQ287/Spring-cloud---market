package com.maket.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.admin.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 根据角色 ID 列表查询权限码
     */
    @Select({
        "<script>",
        "SELECT DISTINCT p.permission_code FROM t_sys_permission p",
        "INNER JOIN t_sys_role_permission rp ON rp.permission_id = p.id",
        "WHERE rp.deleted = 0 AND p.deleted = 0 AND p.status = 1",
        "AND rp.role_id IN",
        "<foreach collection='roleIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>",
        "</script>"
    })
    List<String> selectPermissionCodesByRoleIds(@Param("roleIds") List<Long> roleIds);
}
