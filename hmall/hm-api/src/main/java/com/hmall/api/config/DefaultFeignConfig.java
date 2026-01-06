package com.hmall.api.config;

import cn.hutool.system.UserInfo;
import com.hmall.api.fallback.ItemClientFallback;
import com.hmall.common.utils.UserContext;
import feign.Logger;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.context.annotation.Bean;

public class DefaultFeignConfig {
    // 注册关于商品远程调用客户端的fallback
    @Bean
    public ItemClientFallback itemClientFallback() {
        return new ItemClientFallback();
    }

    // 注册feign日志记录级别    none-->basic-->headers-->full
    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }

//     feign请求拦截器
    @Bean
    public RequestInterceptor feignRequestInterceptor() {
        return new RequestInterceptor() {
            @Override
            public void apply(RequestTemplate requestTemplate) {
            //     获取线程变量中的用户id
                Long userId = UserContext.getUser();
            //     设置到feign请求头
                if (userId != null) {
                    requestTemplate.header("user-info", String.valueOf(userId));
                }
            }
        };
    }

}
