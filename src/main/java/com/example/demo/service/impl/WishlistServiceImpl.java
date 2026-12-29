package com.example.demo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.demo.entity.Game;
import com.example.demo.entity.Wishlist;
import com.example.demo.mapper.GameMapper;
import com.example.demo.mapper.WishlistMapper;
import com.example.demo.service.WishlistService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WishlistServiceImpl extends ServiceImpl<WishlistMapper, Wishlist> implements WishlistService {

    @Resource
    private GameMapper gameMapper;

    @Override
    public List<Wishlist> listMy() {
        long uid = StpUtil.getLoginIdAsLong();
        List<Wishlist> list = list(new LambdaQueryWrapper<Wishlist>()
                .eq(Wishlist::getUserId, uid).orderByDesc(Wishlist::getCreateTime));
        if (!list.isEmpty()) {
            List<Long> ids = list.stream().map(Wishlist::getGameId).collect(Collectors.toList());
            Map<Long, Game> games = gameMapper.selectBatchIds(ids).stream()
                    .collect(Collectors.toMap(Game::getId, Function.identity()));
            for (Wishlist w : list) w.setGame(games.get(w.getGameId()));
        }
        return list;
    }

    @Override
    public boolean add(Long gameId) {
        long uid = StpUtil.getLoginIdAsLong();
        if (gameMapper.selectById(gameId) == null) {
            throw new RuntimeException("游戏不存在");
        }
        boolean exists = count(new LambdaQueryWrapper<Wishlist>()
                .eq(Wishlist::getUserId, uid).eq(Wishlist::getGameId, gameId)) > 0;
        if (exists) return false;
        Wishlist w = new Wishlist();
        w.setUserId(uid);
        w.setGameId(gameId);
        return save(w);
    }

    @Override
    public void remove(Long gameId) {
        long uid = StpUtil.getLoginIdAsLong();
        remove(new LambdaQueryWrapper<Wishlist>().eq(Wishlist::getUserId, uid).eq(Wishlist::getGameId, gameId));
    }

    @Override
    public long countMy() {
        long uid = StpUtil.getLoginIdAsLong();
        return count(new LambdaQueryWrapper<Wishlist>().eq(Wishlist::getUserId, uid));
    }
}
