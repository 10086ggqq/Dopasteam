package com.example.demo.controller;

import com.example.demo.common.Result;
import com.example.demo.service.WishlistService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 愿望单（需登录）
 */
@RestController
@RequestMapping("/wishlist")
public class WishlistController {
    @Resource
    private WishlistService wishlistService;

    @GetMapping
    public Result list() {
        return Result.success(wishlistService.listMy());
    }

    @GetMapping("/count")
    public Result count() {
        return Result.success(wishlistService.countMy());
    }

    /**
     * 加入愿望单
     */
    @PostMapping("/{gameId}")
    public Result add(@PathVariable Long gameId) {
        return Result.success(wishlistService.add(gameId));
    }

    /**
     * 从愿望单移除
     */
    @DeleteMapping("/{gameId}")
    public Result remove(@PathVariable Long gameId) {
        wishlistService.remove(gameId);
        return Result.success();
    }
}
