package com.example.demo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.demo.entity.Cart;
import com.example.demo.entity.Game;
import com.example.demo.entity.Wishlist;
import com.example.demo.mapper.CartMapper;
import com.example.demo.mapper.GameMapper;
import com.example.demo.mapper.WishlistMapper;
import com.example.demo.service.CartService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements CartService {

    @Resource
    private GameMapper gameMapper;
    @Resource
    private WishlistMapper wishlistMapper;

    @Override
    public List<Cart> listMyCart() {
        long uid = StpUtil.getLoginIdAsLong();
        List<Cart> carts = list(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, uid).orderByDesc(Cart::getCreateTime));
        // 批量查出对应的游戏信息并回填，同时标记是否已在愿望单
        if (!carts.isEmpty()) {
            List<Long> ids = carts.stream().map(Cart::getGameId).collect(Collectors.toList());
            Map<Long, Game> games = gameMapper.selectBatchIds(ids).stream()
                    .collect(Collectors.toMap(Game::getId, Function.identity()));
            Set<Long> wished = new HashSet<>(wishlistMapper.selectList(new LambdaQueryWrapper<Wishlist>()
                            .eq(Wishlist::getUserId, uid).in(Wishlist::getGameId, ids))
                    .stream().map(Wishlist::getGameId).collect(Collectors.toList()));
            for (Cart c : carts) {
                c.setGame(games.get(c.getGameId()));
                c.setAdded(wished.contains(c.getGameId()));
            }
        }
        return carts;
    }

    @Override
    public boolean add(Long gameId) {
        long uid = StpUtil.getLoginIdAsLong();
        if (gameMapper.selectById(gameId) == null) {
            throw new RuntimeException("游戏不存在");
        }
        if (countMy() >= 50) {
            throw new RuntimeException("购物车已满");
        }
        boolean exists = count(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, uid).eq(Cart::getGameId, gameId)) > 0;
        if (exists) return false;
        Cart cart = new Cart();
        cart.setUserId(uid);
        cart.setGameId(gameId);
        return save(cart);
    }

    @Override
    public void remove(Long gameId) {
        long uid = StpUtil.getLoginIdAsLong();
        remove(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, uid).eq(Cart::getGameId, gameId));
    }

    @Override
    public void clear() {
        long uid = StpUtil.getLoginIdAsLong();
        remove(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, uid));
    }

    @Override
    public long countMy() {
        long uid = StpUtil.getLoginIdAsLong();
        return count(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, uid));
    }
}
