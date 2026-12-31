package com.example.demo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.demo.entity.*;
import com.example.demo.mapper.OrderItemMapper;
import com.example.demo.mapper.OrderMapper;
import com.example.demo.mapper.UserMapper;
import com.example.demo.service.CartService;
import com.example.demo.service.OrderService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    @Resource
    private OrderItemMapper orderItemMapper;
    @Resource
    private CartService cartService;
    @Resource
    private UserMapper userMapper;

    @Override
    @Transactional
    public Order checkout(List<Long> gameIds) {
        long uid = StpUtil.getLoginIdAsLong();
        List<Cart> carts = cartService.listMyCart();
        if (gameIds != null && !gameIds.isEmpty()) {
            // 只结算购物车中指定的游戏
            carts = carts.stream().filter(c -> gameIds.contains(c.getGameId())).collect(Collectors.toList());
        }
        if (carts.isEmpty()) {
            throw new RuntimeException("购物车是空的");
        }
        Set<Long> owned = myOwnedGameIds();
        if (carts.stream().anyMatch(c -> owned.contains(c.getGameId()))) {
            throw new RuntimeException("购物车中包含您已经拥有的游戏，请先移除");
        }

        Order order = new Order();
        order.setOrderNo(genOrderNo());
        order.setUserId(uid);
        order.setStatus(0);
        BigDecimal total = BigDecimal.ZERO;
        order.setTotalAmount(total);
        save(order);

        List<OrderItem> items = new ArrayList<>();
        for (Cart c : carts) {
            Game g = c.getGame();
            if (g == null) continue;
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setUserId(uid);
            item.setGameId(g.getId());
            item.setGameName(g.getName());
            item.setPrice(g.getPrice() == null ? BigDecimal.ZERO : g.getPrice());
            items.add(item);
            total = total.add(item.getPrice());
        }
        items.forEach(orderItemMapper::insert);
        order.setTotalAmount(total);
        updateById(order);
        order.setItems(items);

        // 已结算的商品从购物车移除
        for (Cart c : carts) {
            cartService.remove(c.getGameId());
        }
        return order;
    }

    @Override
    @Transactional
    public Order pay(Long orderId, String payMethod) {
        long uid = StpUtil.getLoginIdAsLong();
        // 支付方式白名单校验（新增 balance：使用钱包余额支付，余额来自接收的礼物卡）
        Set<String> allowedMethods = Set.of("wechat", "alipay", "unionpay", "card", "balance");
        if (payMethod == null || !allowedMethods.contains(payMethod)) {
            throw new RuntimeException("不支持的支付方式");
        }
        Order order = getMy(orderId);
        if (order.getStatus() == 1) {
            throw new RuntimeException("该订单已支付，请勿重复支付");
        }
        if ("balance".equals(payMethod)) {
            // 先原子扣减余额（余额不足返回 0 直接抛错回滚），再走订单状态流转；任一步失败整事务回滚
            if (userMapper.decreaseBalance(uid, order.getTotalAmount()) != 1) {
                throw new RuntimeException("钱包余额不足，请接收礼物卡或使用其他支付方式");
            }
        }
        // 使用带状态条件的原子更新防止并发重复支付（乐观并发控制）
        boolean updated = update(new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Order>()
                .eq(Order::getId, orderId)
                .eq(Order::getUserId, uid)
                .eq(Order::getStatus, 0)
                .set(Order::getStatus, 1)
                .set(Order::getPayMethod, payMethod)
                .set(Order::getPayTime, LocalDateTime.now()));
        if (!updated) {
            throw new RuntimeException("该订单已支付，请勿重复支付");
        }
        order.setStatus(1);
        order.setPayMethod(payMethod);
        order.setPayTime(LocalDateTime.now());
        order.setItems(orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)));
        return order;
    }

    @Override
    public List<Order> listMy() {
        long uid = StpUtil.getLoginIdAsLong();
        List<Order> orders = list(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, uid).orderByDesc(Order::getCreateTime));
        if (orders.isEmpty()) return orders;
        List<Long> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());
        Map<Long, List<OrderItem>> itemsByOrder = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                        .in(OrderItem::getOrderId, orderIds))
                .stream().collect(Collectors.groupingBy(OrderItem::getOrderId));
        for (Order o : orders) o.setItems(itemsByOrder.getOrDefault(o.getId(), new ArrayList<>()));
        return orders;
    }

    @Override
    public Order getMy(Long orderId) {
        long uid = StpUtil.getLoginIdAsLong();
        Order order = getById(orderId);
        if (order == null || !order.getUserId().equals(uid)) {
            throw new RuntimeException("订单不存在");
        }
        order.setItems(orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)));
        return order;
    }

    @Override
    public List<OrderItem> myLibrary() {
        long uid = StpUtil.getLoginIdAsLong();
        // 已支付订单里的明细 = 已拥有的游戏
        List<Order> paid = list(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, uid).eq(Order::getStatus, 1));
        if (paid.isEmpty()) return new ArrayList<>();
        List<Long> orderIds = paid.stream().map(Order::getId).collect(Collectors.toList());
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, orderIds).orderByDesc(OrderItem::getCreateTime));
        // 同一游戏只保留最早的一条
        Map<Long, OrderItem> uniq = new LinkedHashMap<>();
        Set<Long> seen = new HashSet<>();
        for (int i = items.size() - 1; i >= 0; i--) {
            OrderItem it = items.get(i);
            if (seen.add(it.getGameId())) uniq.put(it.getGameId(), it);
        }
        return new ArrayList<>(uniq.values());
    }

    @Override
    public Set<Long> myOwnedGameIds() {
        long uid = StpUtil.getLoginIdAsLong();
        return myLibrary().stream().map(OrderItem::getGameId).collect(Collectors.toSet());
    }

    /**
     * 生成订单号：Steam 风格的 10 位数字
     */
    private String genOrderNo() {
        return DateTimeFormatter.ofPattern("yyMMdd").format(LocalDateTime.now())
                + RandomUtil.randomNumbers(6) + RandomUtil.randomNumbers(2);
    }
}
