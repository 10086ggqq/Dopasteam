package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("`user`")

public class User {
        @TableId(value = "id", type = IdType.AUTO)
        private Long id;
        // 登录账号
        private String username;
        // 密码（BCrypt 加密），不返回给前端，也不打印到日志/toString
        @JsonIgnore
        @ToString.Exclude
        private String password;
        // 昵称（Steam 风格的显示名称）
        private String name;
        private Integer age;
        @ToString.Exclude
        private String email;
        // 钱包余额（元）：接收数字礼物卡后入账，可用于购买游戏
        private BigDecimal balance = BigDecimal.ZERO;
        // 注册时的客户端 IP（仅后端限流使用，不返回给前端，不打印到日志）
        @JsonIgnore
        @ToString.Exclude
        private String registerIp;
        // 注册时的设备指纹哈希（仅后端限流使用，不返回给前端，不打印到日志）
        @JsonIgnore
        @ToString.Exclude
        private String registerDevice;
        @TableField(value = "create_time", fill = FieldFill.INSERT)
        @JsonFormat( pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
        @TableField(value = "update_time", fill = FieldFill.UPDATE)
        @JsonFormat( pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime updateTime;

}
