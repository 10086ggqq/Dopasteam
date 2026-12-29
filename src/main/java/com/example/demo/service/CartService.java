package com.example.demo.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.example.demo.entity.Cart;

import java.util.List;

public interface CartService extends IService<Cart> {
    /**
     * 当前用户的购物车（含游戏信息）
     */
    List<Cart> listMyCart();

    /**
     * 加入购物车（已存在则不重复添加）
     */
    boolean add(Long gameId);

    /**
     * 从购物车移除
     */
    void remove(Long gameId);

    /**
     * 清空购物车
     */
    void clear();

    /**
     * 购物车数量
     */
    long countMy();
}
