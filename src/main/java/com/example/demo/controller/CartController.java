package com.example.demo.controller;

import com.example.demo.common.Result;
import com.example.demo.service.CartService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 购物车（需登录）
 */
@RestController
@RequestMapping("/cart")
public class CartController {
    @Resource
    private CartService cartService;

    /**
     * 我的购物车
     */
    @GetMapping
    public Result list() {
        return Result.success(cartService.listMyCart());
    }

    /**
     * 购物车数量（头部显示）
     */
    @GetMapping("/count")
    public Result count() {
        return Result.success(cartService.countMy());
    }

    /**
     * 加入购物车
     */
    @PostMapping("/{gameId}")
    public Result add(@PathVariable Long gameId) {
        return Result.success(cartService.add(gameId));
    }

    /**
     * 从购物车移除
     */
    @DeleteMapping("/{gameId}")
    public Result remove(@PathVariable Long gameId) {
        cartService.remove(gameId);
        return Result.success();
    }

    /**
     * 清空购物车
     */
    @DeleteMapping
    public Result clear() {
        cartService.clear();
        return Result.success();
    }
}
