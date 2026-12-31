package com.example.demo;

import com.example.demo.mapper.UserMapper;
import com.example.demo.service.UserService;
import com.example.demo.util.RedisUtil;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class DemoApplicationTests {
    @Autowired
    private UserMapper usermapper;
    @Autowired
    private UserService userService;
    @Resource
    private RedisUtil redisUtil;

    @Test
    void contextLoads() {
        // 只断言查询可用，不把含密码哈希、邮箱、IP、设备指纹的 User 实体打印到日志
        assertNotNull(usermapper.selectList(null));
    }

    @Test
    void contextService() {
        assertNotNull(userService.list());
    }

    @Test
    void contextRedis() {
        // 使用无敏感信息的临时值测试 Redis，并设置短 TTL、用完即删；不缓存全量用户表
        String key = "test:redis:smoke";
        try {
            assertTrue(redisUtil.set(key, "ok", 60));
        } finally {
            redisUtil.del(key);
        }
    }
}
