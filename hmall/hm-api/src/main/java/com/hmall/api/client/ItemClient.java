package com.hmall.api.client;

import com.hmall.api.config.DefaultFeignConfig;
import com.hmall.api.dto.ItemDTO;
import com.hmall.api.dto.OrderDetailDTO;
import com.hmall.api.fallback.ItemClientFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

// 标注该类是一个FeignClient（feign客户端），然后指定了微服务的名称，可以访问该微服务下的所有接口，并基于负载均衡选择一个服务实例
@FeignClient(value = "item-service", fallbackFactory = ItemClientFallback.class, configuration = DefaultFeignConfig.class)
public interface ItemClient {
    //     在接口内：编写要远程调用的方法，可以参考自 服务提供者对应的接口
    @GetMapping("/items")
    public List<ItemDTO> queryItemByIds(@RequestParam("ids") Collection<Long> ids);

    @PutMapping("/items/stock/deduct")
    public void deductStock(@RequestBody List<OrderDetailDTO> items);
}
