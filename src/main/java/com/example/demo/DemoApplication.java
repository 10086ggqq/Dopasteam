package com.example.demo;

import cn.dev33.satoken.SaManager;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.accept.MissingApiVersionException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@SpringBootApplication
@RestController


public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
        System.out.println("启动成功，Sa-Token 配置如下：" + SaManager.getConfig());
    }

//    @RequestMapping("/hello")
//    public String hello() {
//        return "Hello World";


//    @GetMapping
//    public String get(){
//        return "获得";
//    }
    @GetMapping("/{id}")
    public String index1(@PathVariable long id){
        System.out.printf("ID=%s\n",id);
        return "获取数字";
    }
    @GetMapping
    public String index2(@RequestParam long id,@RequestParam String name){
        System.out.printf("ID=%s,name=%s\n",id,name);
        return "获取网站信息";
    }
    @PostMapping
    public  String index3(@RequestBody Map<String,String>map){
        System.out.printf(map.toString());
        return "post请求成功";
    }

    @PutMapping("/{id}")
    public String index4(@PathVariable long id,@RequestBody Map<String,String>map){
        System.out.printf("id=%s,name=%s\n",id,map);
        return "PUT请求成功";
    }

    @DeleteMapping("/{id}")
    public String index5(@PathVariable long id){
        System.out.printf("id=%s",id);
        return "Delete请求成功";
    }
}
