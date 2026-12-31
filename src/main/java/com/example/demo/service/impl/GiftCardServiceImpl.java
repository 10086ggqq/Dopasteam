package com.example.demo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.demo.entity.GiftCard;
import com.example.demo.entity.User;
import com.example.demo.mapper.GiftCardMapper;
import com.example.demo.mapper.UserMapper;
import com.example.demo.service.GiftCardService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class GiftCardServiceImpl extends ServiceImpl<GiftCardMapper, GiftCard> implements GiftCardService {

    /** 与 Steam 国区数字礼物卡一致的 5 档面额（元） */
    private static final List<BigDecimal> DENOMINATIONS = List.of(
            new BigDecimal("30"), new BigDecimal("60"), new BigDecimal("150"), new BigDecimal("300"), new BigDecimal("600"));

    /** 购买礼物卡支持的支付方式（与官方一致：不使用钱包余额购买礼物卡） */
    private static final Set<String> CARD_PAY_METHODS = Set.of("wechat", "alipay", "unionpay", "card");

    private static final int MAX_MESSAGE_LEN = 200;
    private static final int EXPIRE_DAYS = 30;

    @Resource
    private UserMapper userMapper;

    @Override
    public List<BigDecimal> denominations() {
        return DENOMINATIONS;
    }

    @Override
    public List<Map<String, Object>> recipients(String keyword) {
        long uid = StpUtil.getLoginIdAsLong();
        LambdaQueryWrapper<User> q = new LambdaQueryWrapper<User>()
                .select(User::getId, User::getUsername, User::getName)
                .ne(User::getId, uid);
        if (StrUtil.isNotBlank(keyword)) {
            String kw = keyword.trim();
            if (kw.length() > 30) kw = kw.substring(0, 30);
            final String kwFinal = kw;
            q.and(w -> w.like(User::getUsername, kwFinal).or().like(User::getName, kwFinal));
        }
        q.orderByDesc(User::getId).last("limit 12");
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : userMapper.selectList(q)) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("name", u.getName());
            out.add(m);
        }
        return out;
    }

    @Override
    public GiftCard create(BigDecimal amount, String recipientUsername, String message) {
        long uid = StpUtil.getLoginIdAsLong();
        checkAmount(amount);
        if (StrUtil.isBlank(recipientUsername)) {
            throw new RuntimeException("请选择或输入接收人的账号");
        }
        String uname = recipientUsername.trim();
        if (uname.length() > 50) {
            throw new RuntimeException("接收人账号长度不能超过 50 位");
        }
        User recipient = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, uname).last("limit 1"));
        if (recipient == null) {
            throw new RuntimeException("未找到该接收人账号，请确认对方登录账号是否正确");
        }
        if (recipient.getId().equals(uid)) {
            throw new RuntimeException("不能给自己发送数字礼物卡，请选择好友");
        }

        String msg = StrUtil.isBlank(message) ? "祝你游戏愉快！" : message.trim();
        if (msg.length() > MAX_MESSAGE_LEN) {
            throw new RuntimeException("祝福语长度不能超过 " + MAX_MESSAGE_LEN + " 字");
        }

        User buyer = userMapper.selectById(uid);
        GiftCard card = new GiftCard();
        card.setCardNo(genCardNo());
        card.setBuyerId(uid);
        card.setBuyerName(displayName(buyer));
        card.setRecipientId(recipient.getId());
        card.setRecipientName(displayName(recipient));
        card.setAmount(amount);
        card.setMessage(msg);
        card.setStatus(0);
        card.setCreateTime(LocalDateTime.now());
        card.setUpdateTime(LocalDateTime.now());
        save(card);
        return card;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GiftCard pay(Long id, String payMethod) {
        long uid = StpUtil.getLoginIdAsLong();
        GiftCard card = getOwned(id, uid, true);
        // 幂等：已支付的卡重复提交直接返回，避免网络重试重复扣款
        if (card.getStatus() == 1) {
            return card;
        }
        if (card.getStatus() != 0) {
            throw new RuntimeException("该礼物卡已处理，无法重复支付");
        }
        if (payMethod == null || "balance".equals(payMethod) || !CARD_PAY_METHODS.contains(payMethod)) {
            throw new RuntimeException("购买数字礼物卡不支持钱包余额支付，请选择微信、支付宝、银联或银行卡");
        }
        LocalDateTime now = LocalDateTime.now();
        boolean ok = update(new LambdaUpdateWrapper<GiftCard>()
                .eq(GiftCard::getId, id)
                .eq(GiftCard::getStatus, 0)
                .set(GiftCard::getStatus, 1)
                .set(GiftCard::getPayMethod, payMethod)
                .set(GiftCard::getPayTime, now)
                .set(GiftCard::getExpireTime, now.plusDays(EXPIRE_DAYS)));
        if (!ok) {
            throw new RuntimeException("礼物卡状态已变更，请刷新后重试");
        }
        card.setStatus(1);
        card.setPayMethod(payMethod);
        card.setPayTime(now);
        card.setExpireTime(now.plusDays(EXPIRE_DAYS));
        return card;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<GiftCard> listMy(String type) {
        long uid = StpUtil.getLoginIdAsLong();
        // 惰性结算：本人相关、已过 30 天接收期的卡片自动退回购买人钱包
        List<GiftCard> expired = list(new LambdaQueryWrapper<GiftCard>()
                .eq(GiftCard::getStatus, 1)
                .isNotNull(GiftCard::getExpireTime)
                .lt(GiftCard::getExpireTime, LocalDateTime.now())
                .and(w -> w.eq(GiftCard::getBuyerId, uid).or().eq(GiftCard::getRecipientId, uid)));
        for (GiftCard c : expired) {
            doRefund(c);
        }

        LambdaQueryWrapper<GiftCard> q = new LambdaQueryWrapper<>();
        String t = type == null ? "all" : type;
        switch (t) {
            case "received" -> q.eq(GiftCard::getRecipientId, uid).ne(GiftCard::getStatus, 0);
            case "sent" -> q.eq(GiftCard::getBuyerId, uid);
            default -> q.and(w -> w.eq(GiftCard::getBuyerId, uid)
                    .or().eq(GiftCard::getRecipientId, uid)).ne(GiftCard::getStatus, 0);
        }
        q.orderByDesc(GiftCard::getCreateTime).orderByDesc(GiftCard::getId).last("limit 200");
        return list(q);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GiftCard accept(Long id) {
        long uid = StpUtil.getLoginIdAsLong();
        GiftCard card = getOwned(id, uid, false);
        if (!card.getRecipientId().equals(uid)) {
            throw new RuntimeException("只能接收发给自己的礼物卡");
        }
        if (card.getStatus() != 1) {
            throw new RuntimeException(card.getStatus() == 2 ? "该礼物卡已接收，请勿重复领取" : "该礼物卡当前不可接收");
        }
        LocalDateTime now = LocalDateTime.now();
        boolean ok = update(new LambdaUpdateWrapper<GiftCard>()
                .eq(GiftCard::getId, id)
                .eq(GiftCard::getStatus, 1)
                .set(GiftCard::getStatus, 2)
                .set(GiftCard::getAcceptTime, now));
        if (!ok) {
            throw new RuntimeException("礼物卡已被领取或退回");
        }
        if (userMapper.increaseBalance(uid, card.getAmount()) != 1) {
            throw new RuntimeException("钱包入账失败，请稍后重试");
        }
        card.setStatus(2);
        card.setAcceptTime(now);
        return card;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GiftCard reject(Long id) {
        long uid = StpUtil.getLoginIdAsLong();
        GiftCard card = getOwned(id, uid, false);
        if (!card.getRecipientId().equals(uid)) {
            throw new RuntimeException("只能操作发给自己的礼物卡");
        }
        if (card.getStatus() != 1) {
            throw new RuntimeException("该礼物卡当前不可退回");
        }
        if (!doRefund(card)) {
            throw new RuntimeException("礼物卡状态已变更，请刷新后查看");
        }
        card.setStatus(3);
        return card;
    }

    /** 原子 1->3 状态流转 + 款项退回购买人钱包（并发只退一次） */
    private boolean doRefund(GiftCard card) {
        boolean ok = update(new LambdaUpdateWrapper<GiftCard>()
                .eq(GiftCard::getId, card.getId())
                .eq(GiftCard::getStatus, 1)
                .set(GiftCard::getStatus, 3));
        if (ok) {
            userMapper.increaseBalance(card.getBuyerId(), card.getAmount());
        }
        return ok;
    }

    private GiftCard getOwned(Long id, long uid, boolean isBuyer) {
        if (id == null) throw new RuntimeException("礼物卡不存在");
        GiftCard card = getById(id);
        if (card == null) throw new RuntimeException("礼物卡不存在");
        Long owner = isBuyer ? card.getBuyerId() : card.getRecipientId();
        if (owner == null || owner != uid) {
            throw new RuntimeException("礼物卡不存在");
        }
        return card;
    }

    private void checkAmount(BigDecimal amount) {
        if (amount == null) throw new RuntimeException("请选择礼物卡金额");
        for (BigDecimal d : DENOMINATIONS) {
            if (amount.compareTo(d) == 0) return;
        }
        throw new RuntimeException("不支持该礼物卡金额，可选面额：30 / 60 / 150 / 300 / 600 元");
    }

    private static String displayName(User u) {
        if (u == null) return "Steam 用户";
        return StrUtil.isBlank(u.getName()) ? u.getUsername() : u.getName();
    }

    private static String genCardNo() {
        return "GC" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss")) + RandomUtil.randomNumbers(6);
    }
}
