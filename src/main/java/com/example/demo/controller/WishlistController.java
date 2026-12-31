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
    public Result list(@RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "rank") String sort) {
        return Result.success(wishlistService.listMy(keyword, sort));
    }

    /**
     * 拖拽重排自定义排名：body {"gameIds":[...按新顺序...]}
     */
    @PutMapping("/rank")
    public Result rank(@RequestBody java.util.Map<String, java.util.List<Long>> body) {
        wishlistService.reorder(body == null ? null : body.get("gameIds"));
        return Result.success();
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
