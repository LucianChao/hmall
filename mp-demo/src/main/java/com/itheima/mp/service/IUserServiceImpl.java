package com.itheima.mp.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.itheima.mp.domain.dto.PageDTO;
import com.itheima.mp.domain.po.Address;
import com.itheima.mp.domain.po.User;
import com.itheima.mp.domain.query.PageQuery;
import com.itheima.mp.domain.vo.AddressVO;
import com.itheima.mp.domain.vo.UserVO;
import com.itheima.mp.enums.UserStatus;
import com.itheima.mp.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class IUserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Autowired
    private UserMapper userMapper;

    // public IUserServiceImpl(UserMapper userMapper) {
    //     this.userMapper = userMapper;
    // }

    @Override
    public void deductionBalanceById(Long id, int amount) {
        //     1.判断用户是否正常（账户状态）
        User user = getById(id);
        if (user == null || user.getStatus() == UserStatus.FROZEN) {
            throw new RuntimeException("用户状态异常或者用户不存在");
        }
        //     2.判断余额是否充足，当前账户余额 - 扣减金额 > 0
        if (user.getBalance() < amount) {
            throw new RuntimeException("余额不足");
        }
        //     3.扣减金额
        // 获取扣减之后的余额
        int remainBalance = user.getBalance() - amount;

        // userMapper.updateBalanceById(id, amount);

        // update user set balance = ? ,status = 2 where id = ?
        // update user set balance = ? where id = ?
        this.lambdaUpdate()
                .set(User::getBalance, remainBalance)    // 设置余额
                .set(remainBalance == 0, User::getStatus, 2)  // 账户余额为0，账户状态改为2
                .eq(User::getId, id) // 设置id
                .update();
    }


    @Override
    public UserVO queryUserAndAddressesById(Long id) {
        // 1.查询用户信息
        User user = getById(id);
        UserVO userVO = BeanUtil.copyProperties(user, UserVO.class);
        // 2.根据用户id查询其对应的用户地址列表，然后转换为vo列表，设置进userVO中
        List<Address> addressList = Db.lambdaQuery(Address.class)
                .eq(Address::getUserId, id)
                .list();
        List<AddressVO> addressVOS = BeanUtil.copyToList(addressList, AddressVO.class);
        userVO.setAddresses(addressVOS);
        return userVO;
    }

    @Override
    public List<UserVO> queryUserAndAddressesByIds(List<Long> ids) {
        // 1.根据id查询用户列表
        List<User> userList = listByIds(ids);
        List<UserVO> userVOList = BeanUtil.copyToList(userList, UserVO.class);
        // 2.根据id查询用户对应的地址列表
        List<Address> addressList = Db.lambdaQuery(Address.class)
                .in(Address::getUserId, ids)
                .list();
        List<AddressVO> addressVOS = BeanUtil.copyToList(addressList, AddressVO.class);
        // 将地址列表集合转换为：map<用户id,地址列表>
        Map<Long, List<AddressVO>> userAddressMap = addressVOS.stream().collect(Collectors.groupingBy(AddressVO::getUserId));
        // 就可以循环用户列表，根据用户id从map中获取对应的地址列表
        for (UserVO userVO : userVOList) {
            List<AddressVO> addressVOList = userAddressMap.get(userVO.getId());
            userVO.setAddresses(addressVOList);
        }
        return userVOList;
    }

    @Override
    public List<AddressVO> queryAddressesById(Long id) {
        User user = getById(id);
        if (user == null || user.getStatus() == UserStatus.FROZEN) {
            throw new RuntimeException("用户状态异常或者用户不存在");
        }
        List<Address> addressList = Db.lambdaQuery(Address.class)
                .eq(Address::getUserId, id)
                .list();
        return BeanUtil.copyToList(addressList, AddressVO.class);
    }

    @Override
    public PageDTO<UserVO> pageQuery( PageQuery pageQuery) {
        // log.info("分页查询参数：{}", pageQuery);
        return null;
    }


}
