package com.hmall.cart.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmall.api.client.ItemClient;
import com.hmall.cart.config.CartProperties;
import com.hmall.common.exception.BizIllegalException;
import com.hmall.common.utils.BeanUtils;
import com.hmall.common.utils.CollUtils;
import com.hmall.common.utils.UserContext;
import com.hmall.cart.domain.dto.CartFormDTO;
import com.hmall.api.dto.ItemDTO;
import com.hmall.cart.domain.po.Cart;
import com.hmall.cart.domain.vo.CartVO;
import com.hmall.cart.mapper.CartMapper;
import com.hmall.cart.service.ICartService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 订单详情表 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2023-05-05
 */
@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(CartProperties.class)
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements ICartService {

    // private final IItemService itemService;
    private final RestTemplate restTemplate;
    private final DiscoveryClient discoveryClient;
    private final ItemClient itemClient;
    private final CartProperties cartProperties;

    @Override
    public void addItem2Cart(CartFormDTO cartFormDTO) {
        // 如果已经添加过，则添加购买数量；如果没添加过，新增一条购物车记录。一个用户最多添加10个商品
        Long userId = UserContext.getUser();
        // 1. 检查商品是否已经存在，如果存在则添加数量
        if (checkItemExists(cartFormDTO.getItemId(), userId)) {
            lambdaUpdate()
                    .eq(Cart::getUserId, userId)
                    .eq(Cart::getItemId, cartFormDTO.getItemId())
                    .setSql("num = num + 1")
                    .update();
        } else {
            // 检查商品数量是否超过限制
            checkCartsFull(userId);
            // 2.如果不存在就新增
            Cart cart = BeanUtils.copyProperties(cartFormDTO, Cart.class);
            cart.setUserId(userId);
            cart.setNum(1);
            cart.setCreateTime(LocalDateTime.now());
            cart.setUpdateTime(LocalDateTime.now());
            save(cart);
        }
    }

    @Override
    public List<CartVO> queryMyCarts() {
        List<Cart> cartList = lambdaQuery()
                .eq(Cart::getUserId, UserContext.getUser())
                .list();
        // List<Cart> cartList = lambdaQuery()
        //         .eq(Cart::getUserId, 1L)
        //         .list();
        // if (CollUtil.isNotEmpty(cartList)) {
        //
        //     List<CartVO> cartVOList = BeanUtils.copyToList(cartList, CartVO.class);
        //     // 需要包含商品的最新价格、状态、库存等信息。
        //     // select * from item where id in (1,2,3)
        //     // 1.1 收集商品id
        //     Set<Long> idsSet = cartVOList.stream().map(CartVO::getItemId).collect(Collectors.toSet());
        //     // 1.2 根据商品id集合查询商品列表
        //     List<Item> itemList = itemService.lambdaQuery().in(Item::getId, idsSet).list();
        //     // 1.3  将商品列表 list -->map<商品id,商品>
        //     Map<Long, Item> itemMap = itemList.stream().collect(Collectors.toMap(Item::getId, Function.identity()));
        //     // 1.4  将每个购物车中的商品信息从map中取出
        //     for (CartVO cartVO : cartVOList) {
        //         Item item = itemMap.get(cartVO.getItemId());
        //         cartVO.setNewPrice(item.getPrice());
        //         cartVO.setStatus(item.getStatus());
        //         cartVO.setStock(item.getStock());
        //     }
        //     // 2.处理商品信息
        //     return cartVOList;
        // }
        // return null;

        // 查询购物车列表
        if (CollUtils.isEmpty(cartList)) {
            return CollUtils.emptyList();
        }

        //     转换VO
        List<CartVO> cartVOList = BeanUtils.copyToList(cartList, CartVO.class);

        //     处理VO中的商品信息
        handleCartItems(cartVOList);

        return cartVOList;
    }

    private void handleCartItems(List<CartVO> vos) {
        // 1.获取商品id
        Set<Long> itemIds = vos.stream().map(CartVO::getItemId).collect(Collectors.toSet());
        // 发送请求，获取商品信息
        // 2.查询商品
        // List<ItemDTO> items = itemService.queryItemByIds(itemIds);
        // List<ItemDTO> items = null;
        //
        // // 获取注册中心item-service的服务列表
        // List<ServiceInstance> instanceList = discoveryClient.getInstances("item-service");
        // // 从服务列表中随机选择一个服务实例
        // ServiceInstance serviceInstance = instanceList.get(RandomUtil.randomInt(instanceList.size()));
        // // 从实例中获取商品微服务的访问地址
        // // String url = "http://localhost:8081/items?ids={ids}";
        // String url = serviceInstance.getUri() + "/items?ids={ids}";
        //
        // ResponseEntity<List<ItemDTO>> response = restTemplate.exchange(url,  // 请求地址
        //         HttpMethod.GET, // 请求方式
        //         null,   // 请求参数实体，因为在路径中携带，所以不需要
        //         new ParameterizedTypeReference<List<ItemDTO>>() {
        //         },  // 返回类型
        //         Map.of("ids", CollUtils.join(itemIds, ","))   // 将集合中的元素转使用逗号分隔
        // );
        // if (response.getStatusCode().is2xxSuccessful()) {
        //     items = response.getBody();
        // }


        List<ItemDTO> items = itemClient.queryItemByIds(itemIds);

        if (CollUtils.isEmpty(items)) {
            return;
        }
        // 3.转为 id 到 item的map
        Map<Long, ItemDTO> itemMap = items.stream().collect(Collectors.toMap(ItemDTO::getId, Function.identity()));
        // 4.写入vo
        for (CartVO v : vos) {
            ItemDTO item = itemMap.get(v.getItemId());
            if (item == null) {
                continue;
            }
            v.setNewPrice(item.getPrice());
            v.setStatus(item.getStatus());
            v.setStock(item.getStock());
        }
    }

    @Override
    public void removeByItemIds(Collection<Long> itemIds) {
        // 1.构建删除条件，userId和itemId
        QueryWrapper<Cart> queryWrapper = new QueryWrapper<Cart>();
        queryWrapper.lambda()
                .eq(Cart::getUserId, UserContext.getUser())
                .in(Cart::getItemId, itemIds);
        // 2.删除
        remove(queryWrapper);
    }

    private void checkCartsFull(Long userId) {
        int count = lambdaQuery().eq(Cart::getUserId, userId).count();
        if (count >= cartProperties.getMaxAmount()) {
            throw new BizIllegalException(StrUtil.format("用户购物车课程不能超过{}", cartProperties.getMaxAmount()));
        }
    }

    private boolean checkItemExists(Long itemId, Long userId) {
        // select count(*) from cart where user_id = ? and item_id = ?
        int count = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getItemId, itemId)
                .count();
        return count > 0;
    }
}
