package com.hmall.cart.listener;

import com.hmall.cart.service.ICartService;
import com.hmall.common.constant.MqConstant;
import com.hmall.common.utils.UserContext;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderStatusListener {
    @Autowired
    private ICartService cartService;

    // 接收来自 cart.clear.queue 的消息，清理用户对应的购物车商品
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "cart.clear.queue",durable = "true"),
            exchange = @Exchange(value = MqConstant.TRADE_EXCHANGE,type = ExchangeTypes.TOPIC,durable = "true"),
            key = MqConstant.ROUTING_KEY_ORDER_CREATE
    ))
    public void listOrderCreateMsg(List<Long> itemIds, @Header("user-info") Long userId) {
        // 获取当前用户 并 设置到 UserContext
        UserContext.setUser(userId);
        // 删除购物车商品
        cartService.removeByItemIds(itemIds);
        // 清理用户信息
        UserContext.removeUser();
    }

}
