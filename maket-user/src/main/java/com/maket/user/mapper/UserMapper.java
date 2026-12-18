package com.maket.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.user.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT balance FROM t_user WHERE id = #{userId}")
    BigDecimal selectBalance(@Param("userId") Long userId);

    @Update("UPDATE t_user SET balance = IFNULL(balance, 0) - #{amount} WHERE id = #{userId} AND IFNULL(balance, 0) >= #{amount}")
    int deductBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Update("UPDATE t_user SET balance = IFNULL(balance, 0) + #{amount} WHERE id = #{userId}")
    int creditBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Insert("INSERT INTO t_balance_log(user_id, amount, direction, biz_no, remark) VALUES(#{userId}, #{amount}, #{direction}, #{bizNo}, #{remark})")
    int insertBalanceLog(@Param("userId") Long userId, @Param("amount") BigDecimal amount,
                         @Param("direction") int direction, @Param("bizNo") String bizNo,
                         @Param("remark") String remark);
}
