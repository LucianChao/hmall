package com.hmall.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmall.common.exception.BadRequestException;
import com.hmall.common.exception.BizIllegalException;
import com.hmall.common.exception.ForbiddenException;
import com.hmall.common.utils.UserContext;
import com.hmall.config.JwtProperties;
import com.hmall.domain.dto.LoginFormDTO;
import com.hmall.domain.po.User;
import com.hmall.domain.vo.UserLoginVO;
import com.hmall.enums.UserStatus;
import com.hmall.mapper.UserMapper;
import com.hmall.service.IUserService;
import com.hmall.utils.JwtTool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

/**
 * <p>
 * 用户表 服务实现类
 * </p>
 *
 * @author 虎哥
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    private final PasswordEncoder passwordEncoder;

    private final JwtTool jwtTool;

    private final JwtProperties jwtProperties;

    @Override
    public UserLoginVO login(LoginFormDTO loginDTO) {
        // 检查用户是否存在
        User user = lambdaQuery().eq(User::getUsername, loginDTO.getUsername()).one();
        if (user == null) {
            throw new ForbiddenException("用户不存在");
        } else if (user.getStatus() == UserStatus.FROZEN) {
            throw new ForbiddenException("用户状态异常！");
        } else if (!passwordEncoder.matches(loginDTO.getPassword(), user.getPassword())) {
            throw new ForbiddenException("用户密码错误");
        } else {
            // 生成令牌
            String token = jwtTool.createToken(user.getId(), jwtProperties.getTokenTTL());

            // 构造返回对象
            UserLoginVO userLoginVO = new UserLoginVO();
            userLoginVO.setUserId(user.getId());
            userLoginVO.setToken(token);
            userLoginVO.setUsername(user.getUsername());
            userLoginVO.setBalance(user.getBalance());
            return userLoginVO;
        }
    }

    @Override
    public void deductMoney(String pw, Integer totalFee) {
        log.info("开始扣款");
        // 1.校验密码
        User user = getById(UserContext.getUser());
        if (user == null || !passwordEncoder.matches(pw, user.getPassword())) {
            // 密码错误
            throw new BizIllegalException("用户密码错误");
        }

        // 2.尝试扣款
        try {
            baseMapper.updateMoney(UserContext.getUser(), totalFee);
        } catch (Exception e) {
            throw new RuntimeException("扣款失败，可能是余额不足！", e);
        }
        log.info("扣款成功");
    }
}
