package com.hmall.trade.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmall.api.dto.ItemDTO;
import com.hmall.common.constant.MqConstant;
import com.hmall.common.domain.MultiDelayMessage;
import com.hmall.common.exception.BadRequestException;
import com.hmall.common.utils.BeanUtils;
import com.hmall.common.utils.UserContext;
import com.hmall.api.dto.OrderDetailDTO;
import com.hmall.trade.constants.TradeMqConstants;
import com.hmall.trade.domain.dto.OrderFormDTO;
import com.hmall.api.po.Order;
import com.hmall.trade.domain.po.OrderDetail;
import com.hmall.trade.mapper.OrderMapper;
import com.hmall.api.client.ItemClient;
import com.hmall.api.client.CartClient;
import com.hmall.trade.service.IOrderDetailService;
import com.hmall.trade.service.IOrderService;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2023-05-05
 */
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements IOrderService {

    private final ItemClient itemClient;
    private final IOrderDetailService detailService;
    private final CartClient cartClient;
    private final RabbitTemplate rabbitTemplate;

    /**
     * 创建订单
     *
     * @param orderFormDTO 订单信息
     * @return 订单id
     */
    @Override
    // @Transactional
    @GlobalTransactional
    public Long createOrder(OrderFormDTO orderFormDTO) {
        // 1.订单数据
        Order order = new Order();
        // 1.1.查询商品
        List<OrderDetailDTO> detailDTOS = orderFormDTO.getDetails();
        // 1.2.获取商品id和数量的Map
        Map<Long, Integer> itemNumMap = detailDTOS.stream()
                .collect(Collectors.toMap(OrderDetailDTO::getItemId, OrderDetailDTO::getNum));
        Set<Long> itemIds = itemNumMap.keySet();
        // 1.3.查询商品
        List<ItemDTO> items = itemClient.queryItemByIds(itemIds);
        if (items == null || items.size() < itemIds.size()) {
            throw new BadRequestException("商品不存在");
        }
        // 1.4.基于商品价格、购买数量计算商品总价：totalFee
        int total = 0;
        for (ItemDTO item : items) {
            total += item.getPrice() * itemNumMap.get(item.getId());
        }
        order.setTotalFee(total);
        // 1.5.其它属性
        order.setPaymentType(orderFormDTO.getPaymentType());
        order.setUserId(UserContext.getUser());
        order.setStatus(1);
        // 1.6.将Order写入数据库order表中
        save(order);

        // 2.保存订单详情
        List<OrderDetail> details = buildDetails(order.getId(), items, itemNumMap);
        detailService.saveBatch(details);

        // 3.清理购物车商品
        // cartClient.deleteCartItemByIds(itemIds);
        try {
            rabbitTemplate.convertAndSend(MqConstant.TRADE_EXCHANGE, MqConstant.ROUTING_KEY_ORDER_CREATE, itemIds, new MessagePostProcessor() {
                // 在消息发送之前，最后对消息进行处理
                @Override
                public Message postProcessMessage(Message message) throws AmqpException {
                    message.getMessageProperties().setHeader("user-info", UserContext.getUser());
                    return message;
                }
            });
        } catch (AmqpException e) {
            log.error("发送订单创建消息失败！订单号为: " + itemIds);
            e.printStackTrace();
        }

        // 4.扣减库存
        try {
            itemClient.deductStock(detailDTOS);
        } catch (Exception e) {
            throw new RuntimeException("库存不足！");
        }
        // 发送延迟消息
        MultiDelayMessage<Long> multiDelayMessage = MultiDelayMessage.of(order.getId(), 5*60*1000,5*60*1000,5*60*1000,5*60*1000,5*60*1000,5*60*1000);
        // MultiDelayMessage<Long> multiDelayMessage = MultiDelayMessage.of(order.getId(), 10*1000,10*1000);
        Integer delay = multiDelayMessage.removeNextDelay();
        rabbitTemplate.convertAndSend(TradeMqConstants.DELAY_EXCHANGE, TradeMqConstants.DELAY_ORDER_ROUTING_KEY, multiDelayMessage,
                message -> {
                    message.getMessageProperties().setDelay(delay);
                    return message;
                });
        // 发送延迟消息
        // rabbitTemplate.convertAndSend(TradeMqConstants.DELAY_EXCHANGE, TradeMqConstants.DELAY_ORDER_ROUTING_KEY,
        //         order.getId(), new MessagePostProcessor() {
        //             @Override
        //             public Message postProcessMessage(Message message) throws AmqpException {
        //                 //     设置延迟时间
        //                 message.getMessageProperties().setDelay(10000);
        //                 return message;
        //             }
        //         });

        return order.getId();
    }


    /**
     * 订单支付成功
     *
     * @param orderId 订单id
     */
    @Override
    public void markOrderPaySuccess(Long orderId) {
/*        // 查询订单
        Order oldOrder = getById(orderId);
        // 如果订单为不是未支付状态则不更新
        if (oldOrder == null || oldOrder.getStatus() > 1) {
            return;
        }
        Order order = new Order();
        order.setId(orderId);
        order.setStatus(2);
        order.setPayTime(LocalDateTime.now());
        updateById(order);*/

        // update order set status = 2, pay_time = now() where id = orderId and status = 1
        lambdaUpdate().set(Order::getStatus, 2)
                .set(Order::getPayTime, LocalDateTime.now())
                .eq(Order::getStatus, 1)
                .eq(Order::getId, orderId)
                .update();
    }

    @Override
    @GlobalTransactional
    public void cancelOrder(Long orderId) {
        // 查询对应的商品列表
        List<OrderDetail> orderDetailList = detailService.lambdaQuery().eq(OrderDetail::getOrderId, orderId).list();
        // 修改库存
        List<OrderDetailDTO> orderDetailDTOList = BeanUtils.copyToList(orderDetailList, OrderDetailDTO.class);
        // 购买的商品数量变为负值
        for (OrderDetailDTO orderDetailDTO : orderDetailDTOList) {
            orderDetailDTO.setNum(-orderDetailDTO.getNum());
        }
        itemClient.deductStock(orderDetailDTOList);

        lambdaUpdate().set(Order::getStatus, 5)
                .set(Order::getCloseTime, LocalDateTime.now())
                .eq(Order::getId, orderId)
                .eq(Order::getStatus, 1)
                .update();
    }

    /**
     * 构建订单详情
     *
     * @param orderId 订单id
     * @param items   商品列表
     * @param numMap  商品id和数量的Map
     * @return 订单详情列表
     */
    private List<OrderDetail> buildDetails(Long orderId, List<ItemDTO> items, Map<Long, Integer> numMap) {
        List<OrderDetail> details = new ArrayList<>(items.size());
        for (ItemDTO item : items) {
            OrderDetail detail = new OrderDetail();
            detail.setName(item.getName());
            detail.setSpec(item.getSpec());
            detail.setPrice(item.getPrice());
            detail.setNum(numMap.get(item.getId()));
            detail.setItemId(item.getId());
            detail.setImage(item.getImage());
            detail.setOrderId(orderId);
            details.add(detail);
        }
        return details;
    }
}
