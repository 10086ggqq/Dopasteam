package com.example.demo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.demo.entity.Cart;
import com.example.demo.entity.Game;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.Wishlist;
import com.example.demo.mapper.CartMapper;
import com.example.demo.mapper.GameMapper;
import com.example.demo.mapper.OrderItemMapper;
import com.example.demo.mapper.WishlistMapper;
import com.example.demo.service.GameService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class GameServiceImpl extends ServiceImpl<GameMapper, Game> implements GameService {

    @Resource
    private CartMapper cartMapper;
    @Resource
    private WishlistMapper wishlistMapper;
    @Resource
    private OrderItemMapper orderItemMapper;

    // 列表查询只返回列表/卡片所需字段，不查 about 长简介与 screenshots 长串，降低 DB IO 与网络传输（小内存服务器优化）
    private void selectListColumns(LambdaQueryWrapper<Game> w) {
        w.select(Game::getId, Game::getName, Game::getShortDesc, Game::getPrice, Game::getOriginalPrice,
                Game::getDiscount, Game::getIsFree, Game::getReleaseDate, Game::getReleaseTs,
                Game::getGenres, Game::getTags, Game::getPlatforms, Game::getReviewDesc,
                Game::getReviewTotal, Game::getFeatured);
    }

    private volatile Map<String, Object> homeCache = null;
    private volatile long homeCacheAt = 0L;
    private static final long HOME_CACHE_TTL_MS = 30_000L;

    @Override
    public IPage<Game> findPage(Integer pageNum, Integer pageSize, String keyword, String genre, String tag,
                                String sort, Integer discountOnly, Integer freeOnly) {
        LambdaQueryWrapper<Game> queryWrapper = new LambdaQueryWrapper<>();
        selectListColumns(queryWrapper);
        // 分页参数边界保护：防止超大 pageSize 全表拉取导致资源耗尽
        int pn = pageNum == null ? 1 : Math.max(1, pageNum);
        int ps = pageSize == null ? 20 : Math.min(100, Math.max(1, pageSize));
        // 关键字长度限制，防止超长模糊匹配拖慢查询
        if (keyword != null && keyword.length() > 50) keyword = keyword.substring(0, 50);
        if (genre != null && genre.length() > 50) genre = genre.substring(0, 50);
        if (tag != null && tag.length() > 50) tag = tag.substring(0, 50);
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            queryWrapper.and(x -> x.like(Game::getName, kw)
                    .or().like(Game::getTags, kw)
                    .or().like(Game::getCategories, kw)
                    .or().like(Game::getDeveloper, kw)
                    .or().like(Game::getShortDesc, kw));
        }
        if (genre != null && !genre.isBlank()) {
            // genres 为逗号分隔，使用 FIND_IN_SET 精确匹配
            queryWrapper.apply("FIND_IN_SET({0}, genres)", genre.trim());
        }
        if (tag != null && !tag.isBlank()) {
            queryWrapper.apply("FIND_IN_SET({0}, tags)", tag.trim());
        }
        if (discountOnly != null && discountOnly == 1) {
            queryWrapper.gt(Game::getDiscount, 0);
        }
        if (freeOnly != null && freeOnly == 1) {
            queryWrapper.eq(Game::getIsFree, 1);
        }
        switch (sort == null ? "" : sort) {
            case "price_asc" -> queryWrapper.orderByAsc(Game::getPrice);
            case "price_desc" -> queryWrapper.orderByDesc(Game::getPrice);
            case "release" -> queryWrapper.orderByDesc(Game::getReleaseTs);
            case "discount" -> queryWrapper.orderByDesc(Game::getDiscount);
            case "name" -> queryWrapper.orderByAsc(Game::getName);
            default -> queryWrapper.orderByDesc(Game::getReviewTotal);
        }
        return page(new Page<>(pn, ps), queryWrapper);
    }

    @Override
    public Map<String, Object> home() {
        // 首页聚合数据 30 秒本地缓存，避免高并发时重复查 11 次数据库（2 核小机器减轻 DB 压力）
        if (homeCache != null && System.currentTimeMillis() - homeCacheAt < HOME_CACHE_TTL_MS) {
            return homeCache;
        }
        Map<String, Object> m = buildHome();
        homeCache = m;
        homeCacheAt = System.currentTimeMillis();
        return m;
    }

    private Map<String, Object> buildHome() {
        Map<String, Object> m = new HashMap<>();
        // 轮播精选
        m.put("featured", list(listWrapper().eq(Game::getFeatured, 1).orderByDesc(Game::getSortOrder).last("limit 10")));
        // 为您推荐的特惠
        m.put("specials", list(listWrapper().gt(Game::getDiscount, 0).orderByDesc(Game::getReviewTotal).last("limit 12")));
        // 5 折或更低（多放一些供横向滑动浏览）
        m.put("deepDiscount", list(listWrapper().ge(Game::getDiscount, 50).orderByDesc(Game::getDiscount).last("limit 18")));
        // 热门新品（按发行日期倒序）
        m.put("newTrending", list(listWrapper().eq(Game::getComingSoon, 0).orderByDesc(Game::getReleaseTs).last("limit 10")));
        // 热销商品（按评测数倒序，模拟销量）
        m.put("topSellers", list(listWrapper().orderByDesc(Game::getReviewTotal).last("limit 10")));
        // 人气蹿升的免费游戏
        m.put("freeGames", list(listWrapper().eq(Game::getIsFree, 1).orderByDesc(Game::getReviewTotal).last("limit 10")));
        // 热门即将推出
        m.put("comingSoon", list(listWrapper().eq(Game::getComingSoon, 1).orderByAsc(Game::getReleaseTs).last("limit 10")));
        // 按类型精选区块
        m.put("rpg", byGenre(4, "角色扮演"));
        m.put("strategy", list(listWrapper()
                .and(x -> x.apply("FIND_IN_SET({0}, genres)", "策略").or().apply("FIND_IN_SET({0}, genres)", "模拟"))
                .orderByDesc(Game::getReviewTotal).last("limit 4")));
        m.put("action", byGenre(4, "动作"));
        m.put("adventure", byGenre(4, "冒险"));
        return m;
    }

    private LambdaQueryWrapper<Game> listWrapper() {
        LambdaQueryWrapper<Game> w = new LambdaQueryWrapper<>();
        selectListColumns(w);
        return w;
    }

    private List<Game> byGenre(int limit, String genre) {
        return list(listWrapper()
                .apply("FIND_IN_SET({0}, genres)", genre)
                .orderByDesc(Game::getReviewTotal).last("limit " + limit));
    }

    @Override
    public Game detail(Long id) {
        Game game = getById(id);
        if (game == null) {
            throw new RuntimeException("游戏不存在");
        }
        if (StpUtil.isLogin()) {
            long uid = StpUtil.getLoginIdAsLong();
            Long gid = game.getId();
            game.setOwned(orderItemMapper.selectCount(new LambdaQueryWrapper<OrderItem>()
                    .eq(OrderItem::getUserId, uid).eq(OrderItem::getGameId, gid)) > 0);
            game.setInWishlist(wishlistMapper.selectCount(new LambdaQueryWrapper<Wishlist>()
                    .eq(Wishlist::getUserId, uid).eq(Wishlist::getGameId, gid)) > 0);
            game.setInCart(cartMapper.selectCount(new LambdaQueryWrapper<Cart>()
                    .eq(Cart::getUserId, uid).eq(Cart::getGameId, gid)) > 0);
        }
        return game;
    }

    @Override
    public Map<String, List<String>> filters() {
        // 取出所有游戏的类型与标签，按出现次数统计后返回
        List<Game> all = list(new LambdaQueryWrapper<Game>().select(Game::getGenres, Game::getTags));
        Map<String, Integer> genreCount = new LinkedHashMap<>();
        Map<String, Integer> tagCount = new LinkedHashMap<>();
        for (Game g : all) {
            count(genreCount, g.getGenres());
            count(tagCount, g.getTags());
        }
        Map<String, List<String>> res = new HashMap<>();
        res.put("genres", top(genreCount, 30));
        res.put("tags", top(tagCount, 40));
        return res;
    }

    private void count(Map<String, Integer> map, String csv) {
        if (csv == null || csv.isBlank()) return;
        for (String s : csv.split(",")) {
            String v = s.trim();
            if (!v.isEmpty()) map.merge(v, 1, Integer::sum);
        }
    }

    private List<String> top(Map<String, Integer> map, int n) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(n)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }
}
