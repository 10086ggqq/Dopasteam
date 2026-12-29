package com.example.demo.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;

import java.util.List;
import java.util.Set;

public interface OrderService extends IService<Order> {
    /**
     * 结算：根据购物车（可指定部分游戏）生成待支付订单，并从购物车移除对应商品
     */
    Order checkout(List<Long> gameIds);

    /**
     * 模拟支付：将订单置为已支付，游戏进入用户的库
     */
    Order pay(Long orderId, String payMethod);

    /**
     * 当前用户的全部订单（含明细）
     */
    List<Order> listMy();

    /**
     * 当前用户的单个订单（含明细）
     */
    Order getMy(Long orderId);

    /**
     * 当前用户已拥有的游戏明细（即游戏库）
     */
    List<OrderItem> myLibrary();

    /**
     * 当前用户已拥有的游戏 id 集合
     */
    Set<Long> myOwnedGameIds();
}
