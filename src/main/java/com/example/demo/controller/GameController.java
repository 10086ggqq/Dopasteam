package com.example.demo.controller;

import com.example.demo.common.Result;
import com.example.demo.service.GameService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 游戏相关接口（游客也可浏览）
 */
@RestController
@RequestMapping("/game")
public class GameController {
    @Resource
    private GameService gameService;

    /**
     * 游戏分页
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param keyword  关键字（名称/标签/开发商）
     * @param genre    类型（精确匹配，如 "角色扮演"）
     * @param tag      标签（精确匹配）
     * @param sort     排序：reviews(默认)/price_asc/price_desc/release/discount/name
     * @param discountOnly 1=只看折扣
     * @param freeOnly 1=只看免费
     */
    @GetMapping("/page")
    public Result findPage(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "20") Integer pageSize,
                           @RequestParam(defaultValue = "") String keyword,
                           @RequestParam(defaultValue = "") String genre,
                           @RequestParam(defaultValue = "") String tag,
                           @RequestParam(defaultValue = "") String sort,
                           @RequestParam(defaultValue = "0") Integer discountOnly,
                           @RequestParam(defaultValue = "0") Integer freeOnly) {
        return Result.success(gameService.findPage(pageNum, pageSize, keyword, genre, tag, sort, discountOnly, freeOnly));
    }

    /**
     * 首页各区块数据
     */
    @GetMapping("/home")
    public Result home() {
        return Result.success(gameService.home());
    }

    /**
     * 筛选项：类型 + 热门标签
     */
    @GetMapping("/filters")
    public Result filters() {
        return Result.success(gameService.filters());
    }

    /**
     * 游戏详情
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        return Result.success(gameService.detail(id));
    }
}
