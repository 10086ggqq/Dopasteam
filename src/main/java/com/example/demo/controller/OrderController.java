package com.example.demo.controller;

import com.example.demo.common.Result;
import com.example.demo.entity.Order;
import com.example.demo.service.OrderService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 订单：结算 -> 模拟支付 -> 游戏入库（需登录）
 */
@RestController
@RequestMapping("/order")
public class OrderController {
    @Resource
    private OrderService orderService;

    /**
     * 结算购物车，生成待支付订单
     * @param body 可选 {"gameIds":[730,570]}：只结算指定游戏；不传则结算整个购物车
     */
    @PostMapping("/checkout")
    public Result checkout(@RequestBody(required = false) Map<String, List<Long>> body) {
        List<Long> gameIds = body == null ? null : body.get("gameIds");
        return Result.success(orderService.checkout(gameIds));
    }

    /**
     * 模拟支付
     * @param body {"payMethod":"alipay"} 支付方式：alipay / wechat / card
     */
    @PostMapping("/{id}/pay")
    public Result pay(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String payMethod = body == null ? "alipay" : body.getOrDefault("payMethod", "alipay");
        return Result.success(orderService.pay(id, payMethod));
    }

    /**
     * 我的订单列表
     */
    @GetMapping
    public Result list() {
        return Result.success(orderService.listMy());
    }

    /**
     * 单个订单详情
     */
    @GetMapping("/{id}")
    public Result getOne(@PathVariable Long id) {
        return Result.success(orderService.getMy(id));
    }

    /**
     * 我的游戏库（已购买的游戏）
     */
    @GetMapping("/library")
    public Result library() {
        return Result.success(orderService.myLibrary());
    }
}
