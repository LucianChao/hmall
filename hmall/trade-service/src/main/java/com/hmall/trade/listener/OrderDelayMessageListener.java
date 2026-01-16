package com.hmall.trade.listener;

import com.hmall.api.client.PayClient;
import com.hmall.api.dto.PayOrderDTO;
import com.hmall.api.po.Order;
import com.hmall.common.domain.MultiDelayMessage;
import com.hmall.trade.constants.TradeMqConstants;
import com.hmall.trade.service.IOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor // 自动生成构造函数
public class OrderDelayMessageListener {
    private final IOrderService orderService;
    private final PayClient payClient;
    private final RabbitTemplate rabbitTemplate;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = TradeMqConstants.DELAY_ORDER_QUEUE),
            exchange = @Exchange(name = TradeMqConstants.DELAY_EXCHANGE, delayed = "true"),
            key = TradeMqConstants.DELAY_ORDER_ROUTING_KEY
    ))
    public void listenOrderDelayMessage(MultiDelayMessage<Long> delayMeaasge) {
        Long orderId = delayMeaasge.getData();
        //     查询订单
        Order order = orderService.getById(orderId);
        //     检查订单状态
        if (order == null || order.getStatus() != 1) {
            //     订单不存在或已支付
            return;
        }
        //     未支付，查询流水状态
        PayOrderDTO payOrderDTO = payClient.queryPayOrderByBizOrderNo(orderId);
        // 检查订单状态
        if (payOrderDTO != null && payOrderDTO.getStatus() == 3) {
            //     已支付
            orderService.markOrderPaySuccess(orderId);
            return;
        }
        // 判断是否还有延迟时间片
        if (delayMeaasge.hasNextDelay()) {
            //     需要获取并移除 延迟时间片集合的第一个元素
            Integer delayTime = delayMeaasge.removeNextDelay();
            //     再次发送一个延迟消息
            rabbitTemplate.convertAndSend(TradeMqConstants.DELAY_EXCHANGE, TradeMqConstants.DELAY_ORDER_ROUTING_KEY,
                    delayMeaasge, new MessagePostProcessor() {
                        @Override
                        public Message postProcessMessage(Message message) throws AmqpException {
                            message.getMessageProperties().setDelay(delayTime);
                            return message;
                        }
                    });
            return;
        }
        //     TODO 未支付，取消订单，恢复库存
        orderService.cancelOrder(orderId);
    }
}


