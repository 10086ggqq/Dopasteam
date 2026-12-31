package com.example.demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.demo.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper

public interface UserMapper extends BaseMapper<User> {

    /** 原子增加钱包余额（接收礼物卡/退款入账） */
    @Update("UPDATE `user` SET balance = IFNULL(balance, 0) + #{amount} WHERE id = #{userId}")
    int increaseBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    /** 原子扣减钱包余额（余额不足时不更新、返回 0，防并发超扣） */
    @Update("UPDATE `user` SET balance = balance - #{amount} WHERE id = #{userId} AND IFNULL(balance, 0) >= #{amount}")
    int decreaseBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);
}
