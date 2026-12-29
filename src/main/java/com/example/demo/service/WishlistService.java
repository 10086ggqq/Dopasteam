package com.example.demo.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.example.demo.entity.Wishlist;

import java.util.List;

public interface WishlistService extends IService<Wishlist> {
    /**
     * 当前用户的愿望单（含游戏信息）
     */
    List<Wishlist> listMy();

    /**
     * 加入愿望单（已存在则不重复添加）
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
