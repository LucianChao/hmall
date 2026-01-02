package com.itheima.mp.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.mp.domain.po.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@SpringBootTest
public class UserService {

    @Autowired
    private IUserService userService;

    // 批量插入：一次插入1000条数据
    @Test
    public void tsetBatchInsert() {
        long start = System.currentTimeMillis();
        List<User> list = new ArrayList<>(1000);

        for (int i = 0; i <= 100000; i++) {
            list.add(bulidUser(i));
            if (i % 1000 == 0) {
                userService.saveBatch(list);
                //     保存完后清空集合
                list.clear();
            }
        }
        long end = System.currentTimeMillis();
        System.out.println("耗时：" + (end - start) + "毫秒");
    }

    // 普通插入10万条数据
    @Test
    public void testOneByOne() {
        long start = System.currentTimeMillis();
        for (int i = 0; i <= 100000; i++) {
            userService.save(bulidUser(i));
        }
        long end = System.currentTimeMillis();
        System.out.println("耗时：" + (end - start) + "毫秒");
    }

    private User bulidUser(int i) {
        User user = new User();
        // user.setId(5L);
        user.setUsername("user" + i);
        user.setPassword("123");
        user.setPhone("18688990011");
        user.setBalance(200);
        // user.setInfo("{\"age\": 24, \"intro\": \"英文老师\", \"gender\": \"female\"}");
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        return user;
    }

    // 测试分页
    @Test
    public void testPage() {
        //     创建一个分页对象
        Page<User> page = new Page<>(2, 2);
            // 分页查询 select * from user limit 2,2;
        // limit 起始索引号,  每页记录数
        // 起始索引号 = (当前页-1) * 每页记录数
        Page<User> userPage = userService.page(page);
        //     输出分页信息
        System.out.println("总页数：" + userPage.getPages());
        System.out.println("总记录数：" + userPage.getTotal());
        for (User user : userPage.getRecords()) {
            System.out.println(user);
        }
    }
}
