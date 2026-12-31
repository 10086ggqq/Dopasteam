package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 数字礼物卡（购买后选择收礼人与祝福语，模拟支付后立即交付；接收后金额充入收礼人钱包）
 */
@Data
@TableName("gift_card")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GiftCard {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    // 礼物卡编号
    private String cardNo;
    private Long buyerId;
    // 购买人昵称快照（署名）
    private String buyerName;
    private Long recipientId;
    // 接收人昵称快照
    private String recipientName;
    private BigDecimal amount;
    // 祝福语
    private String message;
    // 0-待支付 1-待接收 2-已接收 3-已退回/已拒绝
    private Integer status;
    private String payMethod;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime payTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime acceptTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expireTime;
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
