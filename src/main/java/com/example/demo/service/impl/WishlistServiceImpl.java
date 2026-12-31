package com.example.demo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.demo.entity.Cart;
import com.example.demo.entity.Game;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.Wishlist;
import com.example.demo.mapper.GameMapper;
import com.example.demo.mapper.WishlistMapper;
import com.example.demo.service.CartService;
import com.example.demo.service.OrderService;
import com.example.demo.service.WishlistService;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WishlistServiceImpl extends ServiceImpl<WishlistMapper, Wishlist> implements WishlistService {

    @Resource
    private GameMapper gameMapper;
    @Resource
    private OrderService orderService;
    @Resource
    private CartService cartService;

    @Override
    public List<Wishlist> listMy(String keyword, String sort) {
        long uid = StpUtil.getLoginIdAsLong();
        // 默认按自定义排名（sort_order 升序）取出，再在内存中做搜索/排序（愿望单规模小，避免复杂联表）
        List<Wishlist> list = list(new LambdaQueryWrapper<Wishlist>()
                .eq(Wishlist::getUserId, uid)
                .orderByAsc(Wishlist::getSortOrder).orderByAsc(Wishlist::getId));
        if (list.isEmpty()) return list;

        List<Long> ids = list.stream().map(Wishlist::getGameId).collect(Collectors.toList());
        Map<Long, Game> games = gameMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Game::getId, Function.identity()));

        // 填充已拥有 / 在购物车状态，与真实 Steam 愿望单行一致
        Set<Long> owned = orderService.myLibrary().stream().map(OrderItem::getGameId).collect(Collectors.toSet());
        Set<Long> inCart = cartService.listMyCart().stream().map(Cart::getGameId).collect(Collectors.toSet());
        for (Wishlist w : list) {
            Game g = games.get(w.getGameId());
            if (g != null) {
                g.setOwned(owned.contains(g.getId()));
                g.setInCart(inCart.contains(g.getId()));
                g.setInWishlist(true);
            }
            w.setGame(g);
        }

        // 关键字搜索（游戏名）
        if (StrUtil.isNotBlank(keyword)) {
            String kw = keyword.trim().toLowerCase();
            list = list.stream().filter(w -> w.getGame() != null
                    && w.getGame().getName() != null
                    && w.getGame().getName().toLowerCase().contains(kw)).collect(Collectors.toList());
        }

        Comparator<Wishlist> cmp = switch (sort == null ? "rank" : sort) {
            case "name" -> Comparator.comparing(w -> nz(w.getGame().getName()), String.CASE_INSENSITIVE_ORDER);
            case "price_asc" -> Comparator.comparing(w -> price(w.getGame()));
            case "price_desc" -> Comparator.comparing((Wishlist w) -> price(w.getGame())).reversed();
            case "discount" -> Comparator.comparing((Wishlist w) -> w.getGame() == null ? 0 : nzInt(w.getGame().getDiscount())).reversed();
            case "release" -> Comparator.comparing((Wishlist w) -> w.getGame() == null ? 0L : nzLong(w.getGame().getReleaseTs())).reversed();
            case "added" -> Comparator.comparing((Wishlist w) -> w.getCreateTime() == null ? java.time.LocalDateTime.MIN : w.getCreateTime()).reversed();
            default -> null; // rank：保持 sort_order 顺序
        };
        if (cmp != null) list = list.stream().sorted(cmp).collect(Collectors.toList());
        return list;
    }

    private static String nz(String s) { return s == null ? "" : s; }
    private static int nzInt(Integer i) { return i == null ? 0 : i; }
    private static long nzLong(Long l) { return l == null ? 0L : l; }
    private static BigDecimal price(Game g) { return g == null || g.getPrice() == null ? BigDecimal.ZERO : g.getPrice(); }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reorder(List<Long> gameIdsInOrder) {
        long uid = StpUtil.getLoginIdAsLong();
        if (gameIdsInOrder == null || gameIdsInOrder.isEmpty()) return;
        List<Wishlist> mine = list(new LambdaQueryWrapper<Wishlist>()
                .eq(Wishlist::getUserId, uid).orderByAsc(Wishlist::getSortOrder).orderByAsc(Wishlist::getId));
        Map<Long, Wishlist> byGame = mine.stream().collect(Collectors.toMap(Wishlist::getGameId, Function.identity()));
        // 先按传入顺序排列有效且不重复的项，再补全未传入的其余愿望单项目，保证 1..N 连续无重复排名
        List<Wishlist> ordered = new java.util.ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Long gid : gameIdsInOrder) {
            Wishlist w = gid == null ? null : byGame.get(gid);
            if (w != null && seen.add(gid)) ordered.add(w);
        }
        for (Wishlist w : mine) {
            if (!seen.contains(w.getGameId())) ordered.add(w);
        }
        int rank = 1;
        for (Wishlist w : ordered) {
            if (w.getSortOrder() == null || w.getSortOrder() != rank) {
                w.setSortOrder(rank);
                updateById(w);
            }
            rank++;
        }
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
        // 新条目排到自定义排名末尾
        Wishlist top = getOne(new LambdaQueryWrapper<Wishlist>()
                .eq(Wishlist::getUserId, uid).orderByDesc(Wishlist::getSortOrder).last("limit 1"), false);
        int max = top != null && top.getSortOrder() != null ? top.getSortOrder() : 0;
        Wishlist w = new Wishlist();
        w.setUserId(uid);
        w.setGameId(gameId);
        w.setSortOrder(max + 1);
        try {
            return save(w);
        } catch (DuplicateKeyException e) {
            // 并发或快速连点撞 uk_user_game 唯一键：幂等视为已在愿望单
            return false;
        }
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
