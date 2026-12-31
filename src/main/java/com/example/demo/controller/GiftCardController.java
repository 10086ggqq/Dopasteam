package com.example.demo.controller;

import com.example.demo.common.Result;
import com.example.demo.service.GiftCardService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * 数字礼物卡：购买 -> 付款立即交付 -> 接收人入钱包余额 / 退回给购买人（均需登录，由 Sa-Token 全局过滤器拦截）
 */
@RestController
@RequestMapping("/giftcard")
public class GiftCardController {
    @Resource
    private GiftCardService giftCardService;

    @GetMapping("/options")
    public Result options() {
        Map<String, Object> m = new HashMap<>();
        m.put("denominations", giftCardService.denominations());
        m.put("defaultMessage", "祝你游戏愉快！");
        m.put("maxMessageLength", 200);
        m.put("expireDays", 30);
        return Result.success(m);
    }

    @GetMapping("/recipients")
    public Result recipients(@RequestParam(defaultValue = "") String keyword) {
        return Result.success(giftCardService.recipients(keyword));
    }

    /**
     * 创建待支付礼物卡：body {"amount":60, "recipientUsername":"...", "message":"..."}
     */
    @PostMapping
    public Result create(@RequestBody(required = false) Map<String, Object> body) {
        if (body == null) return Result.error("请求参数不能为空");
        BigDecimal amount;
        try {
            amount = body.get("amount") == null ? null : new BigDecimal(String.valueOf(body.get("amount")));
        } catch (NumberFormatException e) {
            return Result.error("礼物卡金额格式不正确");
        }
        String recipient = body.get("recipientUsername") == null ? null : String.valueOf(body.get("recipientUsername"));
        String message = body.get("message") == null ? null : String.valueOf(body.get("message"));
        return Result.success(giftCardService.create(amount, recipient, message));
    }

    /**
     * 模拟支付礼物卡并立即交付：body {"payMethod":"wechat"}（wechat / alipay / unionpay / card）
     */
    @PostMapping("/{id}/pay")
    public Result pay(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String payMethod = body == null ? null : body.get("payMethod");
        return Result.success(giftCardService.pay(id, payMethod));
    }

    @GetMapping("/mine")
    public Result mine(@RequestParam(defaultValue = "all") String type) {
        return Result.success(giftCardService.listMy(type));
    }

    @PostMapping("/{id}/accept")
    public Result accept(@PathVariable Long id) {
        return Result.success(giftCardService.accept(id));
    }

    @PostMapping("/{id}/reject")
    public Result reject(@PathVariable Long id) {
        return Result.success(giftCardService.reject(id));
    }
}
