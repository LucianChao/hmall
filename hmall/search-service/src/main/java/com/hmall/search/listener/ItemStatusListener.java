package com.hmall.search.listener;

import com.hmall.common.constant.MqConstant;
import com.hmall.search.service.ISearchService;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ItemStatusListener {
    @Autowired
    private ISearchService searchService;

    // 监听商品上架消息：将商品保存到es
    @RabbitListener(bindings = @QueueBinding(
            // 队列
            value = @Queue(value = "search.item.up.queue", durable = "true"),
            // 交换机
            exchange = @Exchange(value = MqConstant.ITEM_EXCHAHNGE_NAME,type = ExchangeTypes.TOPIC),
            // 路由键
            key = MqConstant.ITEM_UP_KEY
    ))
    public void listenItemUp(Long id) {
        searchService.saveItemByid(id);
    }

    // 监听商品下架消息：将商品从es中删除
    @RabbitListener(bindings = @QueueBinding(
            // 队列
            value = @Queue(value = "search.item.down.queue", durable = "true"),
            // 交换机
            exchange = @Exchange(value = MqConstant.ITEM_EXCHAHNGE_NAME,type = ExchangeTypes.TOPIC),
            // 路由键
            key = MqConstant.ITEM_DOWN_KEY
    ))
    public void listenItemDown(Long id) {
        searchService.deleteItemById(id);
    }
}
