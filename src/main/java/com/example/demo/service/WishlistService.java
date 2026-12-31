package com.example.demo.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.example.demo.entity.Wishlist;

import java.util.List;

public interface WishlistService extends IService<Wishlist> {
    /**
     * 当前用户的愿望单（含游戏信息），支持关键字搜索与多种排序
     * sort: rank(默认,自定义排名) / name / price_asc / price_desc / discount / release / added
     */
    List<Wishlist> listMy(String keyword, String sort);

    /**
     * 拖拽重排：按传入的游戏 ID 顺序重写当前用户的自定义排名
     */
    void reorder(List<Long> gameIdsInOrder);

    /**
     * 加入愿望单（已存在则不重复添加），新条目排到自定义排名末尾
     */
    boolean add(Long gameId);

    /**
     * 从愿望单移除
     */
    void remove(Long gameId);

    /**
     * 愿望单数量
     */
    long countMy();
}
