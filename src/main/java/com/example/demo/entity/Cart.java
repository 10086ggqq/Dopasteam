package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购物车条目
 */
@Data
@TableName("cart")
public class Cart {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long gameId;
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    // 非数据库字段：关联的游戏信息
    @TableField(exist = false)
    private Game game;
    // 非数据库字段：该商品是否已在当前用户的愿望单中
    @TableField(exist = false)
    private Boolean added;
}
