package com.maket.cart.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.maket.cart.dto.CartItem;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.exception.BizException;
import com.maket.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 购物车服务 - 基于Redis Hash实现高性能购物车
 */
@Service
@RequiredArgsConstructor
public class CartService {

    private final StringRedisTemplate redisTemplate;

    /**
     * 添加商品到购物车
     */
    public void addToCart(CartItem item) {
        Long userId = UserContext.requireUserId();
        String cartKey = RedisKeyConst.CART_KEY + userId;
        String skuKey = String.valueOf(item.getSkuId());

        // 检查是否已存在
        Object obj = redisTemplate.opsForHash().get(cartKey, skuKey);
        if (obj != null) {
            CartItem existItem = JSONUtil.toBean(obj.toString(), CartItem.class);
            existItem.setQuantity(existItem.getQuantity() + item.getQuantity());
            redisTemplate.opsForHash().put(cartKey, skuKey, JSONUtil.toJsonStr(existItem));
        } else {
            item.setSelected(true);
            redisTemplate.opsForHash().put(cartKey, skuKey, JSONUtil.toJsonStr(item));
        }
    }

    /**
     * 更新购物车商品数量
     */
    public void updateQuantity(Long skuId, Integer quantity) {
        Long userId = UserContext.requireUserId();
        String cartKey = RedisKeyConst.CART_KEY + userId;
        String skuKey = String.valueOf(skuId);

        Object obj = redisTemplate.opsForHash().get(cartKey, skuKey);
        if (obj == null) {
            throw new BizException("购物车中不存在该商品");
        }
        CartItem item = JSONUtil.toBean(obj.toString(), CartItem.class);
        if (quantity <= 0) {
            redisTemplate.opsForHash().delete(cartKey, skuKey);
        } else {
            item.setQuantity(quantity);
            redisTemplate.opsForHash().put(cartKey, skuKey, JSONUtil.toJsonStr(item));
        }
    }

    /**
     * 删除购物车商品
     */
    public void removeFromCart(List<Long> skuIds) {
        Long userId = UserContext.requireUserId();
        String cartKey = RedisKeyConst.CART_KEY + userId;
        String[] keys = skuIds.stream().map(String::valueOf).toArray(String[]::new);
        redisTemplate.opsForHash().delete(cartKey, keys);
    }

    /**
     * 获取购物车列表
     */
    public List<CartItem> getCartList() {
        Long userId = UserContext.requireUserId();
        String cartKey = RedisKeyConst.CART_KEY + userId;
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(cartKey);
        if (entries.isEmpty()) {
            return Collections.emptyList();
        }
        return entries.values().stream()
                .map(v -> JSONUtil.toBean(v.toString(), CartItem.class))
                .peek(item -> {
                    if (item.getStock() == null || item.getStock() < 1) {
                        item.setStock(999);
                    }
                    if (item.getSelected() == null) {
                        item.setSelected(true);
                    }
                })
                .sorted((a, b) -> {
                    // 按店铺分组，再按添加时间排序
                    if (a.getStoreId() != null && b.getStoreId() != null) {
                        return a.getStoreId().compareTo(b.getStoreId());
                    }
                    return 0;
                })
                .collect(Collectors.toList());
    }

    /**
     * 选中/取消选中
     */
    public void toggleSelected(Long skuId, Boolean selected) {
        Long userId = UserContext.requireUserId();
        String cartKey = RedisKeyConst.CART_KEY + userId;
        String skuKey = String.valueOf(skuId);

        Object obj = redisTemplate.opsForHash().get(cartKey, skuKey);
        if (obj != null) {
            CartItem item = JSONUtil.toBean(obj.toString(), CartItem.class);
            item.setSelected(selected);
            redisTemplate.opsForHash().put(cartKey, skuKey, JSONUtil.toJsonStr(item));
        }
    }

    /**
     * 全选/取消全选
     */
    public void toggleAllSelected(Boolean selected) {
        Long userId = UserContext.requireUserId();
        String cartKey = RedisKeyConst.CART_KEY + userId;
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(cartKey);

        Map<String, String> updates = new HashMap<>();
        entries.forEach((k, v) -> {
            CartItem item = JSONUtil.toBean(v.toString(), CartItem.class);
            item.setSelected(selected);
            updates.put(k.toString(), JSONUtil.toJsonStr(item));
        });
        if (!updates.isEmpty()) {
            redisTemplate.opsForHash().putAll(cartKey, updates);
        }
    }

    /**
     * 获取购物车商品数量
     */
    public int getCartCount() {
        Long userId = UserContext.requireUserId();
        String cartKey = RedisKeyConst.CART_KEY + userId;
        Long size = redisTemplate.opsForHash().size(cartKey);
        return size != null ? size.intValue() : 0;
    }

    /**
     * 清空购物车
     */
    public void clearCart() {
        Long userId = UserContext.requireUserId();
        String cartKey = RedisKeyConst.CART_KEY + userId;
        redisTemplate.delete(cartKey);
    }

    /**
     * 获取选中的商品（用于结算）
     */
    public List<CartItem> getSelectedItems() {
        return getCartList().stream()
                .filter(item -> Boolean.TRUE.equals(item.getSelected()))
                .collect(Collectors.toList());
    }

    /**
     * 结算后移除已购买的商品
     */
    public void removeAfterOrder(Long userId, List<Long> skuIds) {
        if (userId == null || skuIds == null || skuIds.isEmpty()) {
            return;
        }
        String cartKey = RedisKeyConst.CART_KEY + userId;
        Object[] keys = skuIds.stream().map(String::valueOf).toArray();
        redisTemplate.opsForHash().delete(cartKey, keys);
    }
}
