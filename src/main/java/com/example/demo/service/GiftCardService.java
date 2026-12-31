package com.example.demo.service;

import com.example.demo.entity.GiftCard;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface GiftCardService {
    /** 官方可选面额列表（元） */
    List<BigDecimal> denominations();

    /** 搜索可赠送的用户（只返回 id/username/name，排除本人） */
    List<Map<String, Object>> recipients(String keyword);

    /** 创建待支付礼物卡（校验面额、非本人、接收人存在、祝福语长度） */
    GiftCard create(BigDecimal amount, String recipientUsername, String message);

    /** 模拟支付礼物卡：成功后立即交付给接收人（status 0->1），支付后立即生效，不可使用钱包余额购买 */
    GiftCard pay(Long id, String payMethod);

    /** 我的礼物卡：type = received / sent / all（默认 all）；同时惰性结算超期未领取的退回 */
    List<GiftCard> listMy(String type);

    /** 接收人领取礼物卡：金额充入其钱包余额（原子防重） */
    GiftCard accept(Long id);

    /** 接收人退回/拒绝礼物卡：款项退回购买人钱包余额（原子防重） */
    GiftCard reject(Long id);
}
