package com.zzyl;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@SpringBootTest
public class RedisTest {
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    @Test
    public void test() {
        System.out.println(redisTemplate);
    }

    /**
     * 测试redis
     */
    @Test
    public void testString() {
        redisTemplate.opsForValue().set("name", "张三");
        System.out.println(redisTemplate.opsForValue().get("name"));

        //设置过期时间
        redisTemplate.opsForValue().set("age", "18", 10, TimeUnit.SECONDS);
        System.out.println(redisTemplate.opsForValue().get("age"));

        //setnx 设置key-value，如果key不存在则设置成功，如果key已存在则设置失败
        redisTemplate.opsForValue().setIfAbsent("sex", "男");
        redisTemplate.opsForValue().setIfAbsent("sex", "女");
    }

    /**
     * 测试hash
     */
    @Test
    public void testHash() {
        //hash请求
        redisTemplate.opsForHash().put("user", "name", "张三");
        redisTemplate.opsForHash().put("user", "age", "18");

        //根据大Key和小key获取值
        System.out.println(redisTemplate.opsForHash().get("user", "name"));

        //获取所有的小key
        System.out.println(redisTemplate.opsForHash().keys("user"));

        //获取大Key的所有值
        List< Object> list = redisTemplate.opsForHash().values("user");
        System.out.println(list);
    }

    /**
     * 测试list
     */
    @Test
    public void testList() {
        // 插入多个值[a,b,c]
        redisTemplate.opsForList().leftPushAll("mylist", "a", "b", "c");
        // 在列表左边插入一个值[d,a,b,c]
        redisTemplate.opsForList().leftPush("mylist", "d");
        // 获取列表中的数据
        System.out.println(redisTemplate.opsForList().range("mylist", 0, -1));
        // 从左边弹出一个，并获取值，弹出后列表中删除
        System.out.println(redisTemplate.opsForList().leftPop("mylist"));
        // 获取列表的长度
        System.out.println(redisTemplate.opsForList().size("mylist"));
    }

    /**
     * 操作集合类型的数据
     */
    @Test
    public void testSet() {
        // 添加数据
        redisTemplate.opsForSet().add("myset1", "a", "b", "c", "d");
        redisTemplate.opsForSet().add("myset2", "a", "b", "x", "y");
        // 获取集合中的所有成员
        Set<String> members = redisTemplate.opsForSet().members("myset1");
        System.out.println(members);

        // 获取集合大小
        long size = redisTemplate.opsForSet().size("myset1");
        System.out.println(size);

        // 交集
        Set<String> intersection = redisTemplate.opsForSet().intersect("myset1", "myset2");
        System.out.println("交集：" + intersection);
        // 并集
        Set<String> union = redisTemplate.opsForSet().union("myset1", "myset2");
        System.out.println("并集：" + union);
    }

    /**
     * 操作有序集合类型的数据
     */
    @Test
    public void testZset() {
        // 添加数据
        redisTemplate.opsForZSet().add("myzset", "a", 1);
        redisTemplate.opsForZSet().add("myzset", "b", 100);
        redisTemplate.opsForZSet().add("myzset", "c", 20);

        // 获取集合中的所有成员
        Set<String> members = redisTemplate.opsForZSet().range("myzset", 0, -1);
        System.out.println(members);

        // 给a成员的分数增加10
        redisTemplate.opsForZSet().incrementScore("myzset", "a", 10);

        // 删除a、b两个成员
        redisTemplate.opsForZSet().remove("myzset", "a", "b");
    }

}
