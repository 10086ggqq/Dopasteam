package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 愿望单条目
 */
@Data
@TableName("wishlist")
public class Wishlist {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long gameId;
    // 用户自定义排名（"您的排名" 排序与拖拽重排），数值越小越靠前
    private Integer sortOrder;
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    // 非数据库字段：关联的游戏信息
    @TableField(exist = false)
    private Game game;
}
