package com.itheima.mp.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.mp.domain.dto.PageDTO;
import com.itheima.mp.domain.dto.UserFormDTO;
import com.itheima.mp.domain.po.User;
import com.itheima.mp.domain.query.PageQuery;
import com.itheima.mp.domain.query.UserQuery;
import com.itheima.mp.domain.vo.AddressVO;
import com.itheima.mp.domain.vo.UserVO;
import com.itheima.mp.service.IUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@Tag(name = "用户接口")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    // @Autowired
    // private IUserService userService;

    private final IUserService userService;

    @Operation(summary = "新增用户")
    @PostMapping
    public void saveUser(@RequestBody UserFormDTO userFormDTO) {
        // 转换为user
        User user = BeanUtil.copyProperties(userFormDTO, User.class);
        userService.save(user);
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    public void deleteUser(@PathVariable("id") Long id) {
        userService.removeById(id);
    }

    @Operation(summary = "根据id查询用户")
    @GetMapping("/{id}")
    public UserVO queryByid(@PathVariable("id") Long id) {
        // User user = userService.getById(id);
        // return BeanUtil.copyProperties(user, UserVO.class);

        return userService.queryUserAndAddressesById(id);
    }

    @Operation(summary = "根据id批量查询用户")
    @GetMapping
    public List<UserVO> queryByIds(@RequestParam("ids") List<Long> ids) {
        // List<User> userList = userService.listByIds(ids);
        // return BeanUtil.copyToList(userList, UserVO.class);
        return userService.queryUserAndAddressesByIds(ids);

    }

    /**
     * 根据id扣减余额
     *
     * @param id     用户id
     * @param amount 扣减金额
     */
    @Operation(summary = "根据id扣减余额")
    @PutMapping("/{id}/deduction/{amount}")
    public void updateBalance(@PathVariable("id") Long id, @PathVariable("amount") int amount) {
        userService.deductionBalanceById(id, amount);
    }

    @Operation(summary = "根据条件查询用户列表")
    @PostMapping("/list")
    public List<UserVO> queryList(@RequestBody UserQuery userQuery) {
        String username = userQuery.getName();
        Integer status = userQuery.getStatus();
        Integer minBalance = userQuery.getMinBalance();
        Integer maxBalance = userQuery.getMaxBalance();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        // if (StrUtil.isNotBlank(username)){
        //     queryWrapper.lambda().like(User::getUsername,username);
        // }

        // v2.0
        // 条件成立就把条件添加到where中
        // queryWrapper.lambda().like(StrUtil.isNotBlank(username), User::getUsername, username)
        //         .eq(status != null, User::getStatus, status)
        //         .ge(minBalance != null, User::getBalance, minBalance)
        //         .le(maxBalance != null, User::getBalance, maxBalance);
        // List<User> list = userService.list(queryWrapper);

        // v3.0
        List<User> userList = userService.lambdaQuery()
                .like(StrUtil.isNotBlank(username), User::getUsername, username)
                .eq(status != null, User::getStatus, status)
                .ge(minBalance != null, User::getBalance, minBalance)
                .le(maxBalance != null, User::getBalance, maxBalance)
                .list();    // 最终进行查询

        return BeanUtil.copyToList(userList, UserVO.class);


    }

    @Operation(summary = "根据用户id查询收货地址")
    @GetMapping("/{id}/addresses")
    public List<AddressVO> queryAddressesById(@PathVariable("id") Long id) {
        return userService.queryAddressesById(id);
    }

    @Operation(summary = "分页查询")
    @GetMapping("/page")
    public PageDTO<UserVO> queryPage(PageQuery pageQuery) {
        log.info("分页查询参数：{}", pageQuery);
        // return userService.pageQuery(pageQuery);
        Page<Object> mpPage = pageQuery.toMpPage(pageQuery.getSortBy(), pageQuery.getIsAsc());
        return PageDTO.of(mpPage,UserVO.class);
    }
}
