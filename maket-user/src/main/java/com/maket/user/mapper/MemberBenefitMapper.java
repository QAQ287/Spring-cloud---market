package com.maket.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.user.entity.MemberBenefit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MemberBenefitMapper extends BaseMapper<MemberBenefit> {

    @Select("SELECT * FROM t_member_benefit WHERE level = #{level} AND status = 1 ORDER BY sort ASC")
    List<MemberBenefit> selectByLevel(Integer level);

    default List<MemberBenefit> selectAllEnabled() {
        return selectList(new LambdaQueryWrapper<MemberBenefit>().eq(MemberBenefit::getStatus, 1).orderByAsc(MemberBenefit::getSort));
    }
}