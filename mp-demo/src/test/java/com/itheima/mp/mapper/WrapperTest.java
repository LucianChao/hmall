package com.itheima.mp.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.itheima.mp.domain.po.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
public class WrapperTest {
    @Autowired
    private UserMapper userMapper;

    @Test
    public void testQueryWrapper() {
//        条件构造器
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
//        查询的列
        queryWrapper.select("id", "username", "info", "balance");
//        查询条件： 名字带`o`
        queryWrapper.like("username", "o");
//        查询条件： 存款大于等于1000
        queryWrapper.ge("balance", 1000);
//        查询
        List<User> userList = userMapper.selectList(queryWrapper);
//        输出
//        userList.forEach(System.out::println);
        for (User user : userList) {
            System.out.println(user);
        }
    }

    @Test
    public void testLambdaQueryWrapper() {
        LambdaQueryWrapper<User> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.select(User::getId, User::getUsername, User::getInfo, User::getBalance);
        lambdaQueryWrapper.like(User::getUsername, "o");
        lambdaQueryWrapper.ge(User::getBalance, 1000);
        List<User> userList = userMapper.selectList(lambdaQueryWrapper);
        for (User user : userList) {
            System.out.println(user);
        }
    }

    @Test
    public void testQueryWrapperUpdate() {
        User user = new User();
        user.setBalance(2000);
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", "jack");
        int updated = userMapper.update(user, queryWrapper);
    }

    // update user set balance = balance - 200 where id in (1, 2, 4);
    @Test
    void testUpdateWrapper() {
        UpdateWrapper<User> updateWrapper = new UpdateWrapper<>();
//        自定义更新语句，设置的是set
        updateWrapper.setSql("balance = balance - 200");
//        id为1，2，4的用户 -- where id in (1,2,4)
        updateWrapper.in("id", 1, 2, 4);
        userMapper.update(null, updateWrapper);
    }

    //    自定义sql： 更新id为1，2，4的用户的余额，扣200
    @Test
    public void testCustomUpdate() {
        //     构造条件
        LambdaQueryWrapper<User> lambdaQueryWrapper = new LambdaQueryWrapper<>();

        // 自定义更新的语句，设置的是set
        lambdaQueryWrapper.in(User::getId, 1, 2, 4);
        //     调用mapper方法实现功能
        userMapper.updateBalanceByWrapper(200, lambdaQueryWrapper);
    }
}
