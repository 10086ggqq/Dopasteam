package com.example.demo.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.example.demo.entity.Game;

import java.util.List;
import java.util.Map;

public interface GameService extends IService<Game> {
    /**
     * 游戏分页（支持关键字、类型、标签、排序、仅折扣、仅免费）
     */
    IPage<Game> findPage(Integer pageNum, Integer pageSize, String keyword, String genre, String tag,
                         String sort, Integer discountOnly, Integer freeOnly);

    /**
     * 首页所需的各区块数据
     */
    Map<String, Object> home();

    /**
     * 游戏详情（登录状态下附加：是否已拥有 / 在愿望单 / 在购物车）
     */
    Game detail(Long id);

    /**
     * 筛选项：所有类型与热门标签
     */
    Map<String, List<String>> filters();
}
