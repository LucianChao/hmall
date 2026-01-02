package com.itheima.mp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.itheima.mp.domain.dto.PageDTO;
import com.itheima.mp.domain.po.User;
import com.itheima.mp.domain.query.PageQuery;
import com.itheima.mp.domain.vo.AddressVO;
import com.itheima.mp.domain.vo.UserVO;

import java.util.List;

public interface IUserService extends IService<User> {
    /**
     * 根据id扣减余额
     * @param id    用户id
     * @param amount    扣减金额
     */
    void deductionBalanceById(Long id, int amount);


    UserVO queryUserAndAddressesById(Long id);

    List<UserVO> queryUserAndAddressesByIds(List<Long> ids);

    List<AddressVO> queryAddressesById(Long id);

    PageDTO<UserVO> pageQuery(PageQuery pageQuery);
}
