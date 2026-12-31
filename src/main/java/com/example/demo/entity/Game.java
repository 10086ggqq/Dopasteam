package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 游戏（数据来自 Steam 商店，主键直接使用 Steam appid）
 */
@Data
@TableName("`game`")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Game {
    // 直接使用 Steam 的 appid 作为主键，便于与真实 Steam 地址对应（/app/730）
    @TableId(value = "id", type = IdType.INPUT)
    private Long id;
    private String name;
    private String shortDesc;
    private String about;
    private String developer;
    private String publisher;
    // 现价（国区，元）
    private BigDecimal price;
    // 原价（元）
    private BigDecimal originalPrice;
    // 折扣百分比，如 30 表示 -30%
    private Integer discount;
    // 是否免费游玩
    private Integer isFree;
    private String releaseDate;
    // 发行日期时间戳（秒），用于排序
    private Long releaseTs;
    // 是否尚未发行
    private Integer comingSoon;
    // 类型、类别、标签、平台：均为逗号分隔的字符串
    private String genres;
    private String categories;
    private String tags;
    private String platforms;
    private Integer metacritic;
    // 评测概括：好评如潮 / 特别好评 / 多半好评 ...
    private String reviewDesc;
    private Integer reviewTotal;
    private Integer reviewPositive;
    private Integer reviewNegative;
    // 截图路径，逗号分隔（相对 asset 目录）
    private String screenshots;
    // 是否首页轮播精选
    private Integer featured;
    private Integer sortOrder;
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    // 以下为非数据库字段：登录用户的相关状态，详情页使用
    @TableField(exist = false)
    private Boolean owned;
    @TableField(exist = false)
    private Boolean inWishlist;
    @TableField(exist = false)
    private Boolean inCart;
}
