package com.maket.message.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maket.common.constant.MqConst;
import com.maket.common.result.PageResult;
import com.maket.common.utils.UserContext;
import com.maket.message.entity.Message;
import com.maket.message.mapper.MessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 消息服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageMapper messageMapper;

    /**
     * 发送站内消息
     */
    @Transactional(rollbackFor = Exception.class)
    public void sendMessage(Long userId, String title, String content, Integer type, String relatedId) {
        Message msg = new Message();
        msg.setUserId(userId);
        msg.setTitle(title);
        msg.setContent(content);
        msg.setType(type);
        msg.setIsRead(0);
        msg.setRelatedId(relatedId);
        messageMapper.insert(msg);
    }

    /**
     * 获取用户消息列表
     */
    public PageResult<Message> getMessageList(int page, int size, Integer type) {
        Long userId = UserContext.requireUserId();
        Page<Message> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getUserId, userId);
        if (type != null) {
            wrapper.eq(Message::getType, type);
        }
        wrapper.orderByDesc(Message::getCreateTime);
        Page<Message> result = messageMapper.selectPage(pageObj, wrapper);
        return PageResult.of(result);
    }

    /**
     * 标记消息已读
     */
    @Transactional(rollbackFor = Exception.class)
    public void markAsRead(Long messageId) {
        Message msg = messageMapper.selectById(messageId);
        if (msg != null && msg.getIsRead() == 0) {
            msg.setIsRead(1);
            messageMapper.updateById(msg);
        }
    }

    /**
     * 全部标记已读
     */
    public void markAllAsRead() {
        Long userId = UserContext.requireUserId();
        messageMapper.update(null,
                new LambdaUpdateWrapper<Message>()
                        .eq(Message::getUserId, userId)
                        .eq(Message::getIsRead, 0)
                        .set(Message::getIsRead, 1));
    }

    /**
     * 删除消息
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteMessage(Long messageId) {
        messageMapper.deleteById(messageId);
    }

    /**
     * 获取未读消息数
     */
    public long getUnreadCount() {
        Long userId = UserContext.getUserId();
        if (userId == null) return 0;
        return messageMapper.selectCount(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getUserId, userId)
                        .eq(Message::getIsRead, 0));
    }
}

/**
 * MQ消费者 - 监听订单支付成功消息
 * 消息格式: {"userId":1,"orderSn":"xxx","payAmount":99.00}
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = MqConst.TOPIC_ORDER_PAY, consumerGroup = "maket-message-order-pay")
class OrderPayConsumer implements RocketMQListener<String> {

    private final MessageService messageService;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(String message) {
        log.info("收到订单支付成功消息: {}", message);
        try {
            JsonNode json = objectMapper.readTree(message);
            Long userId = json.has("userId") ? json.get("userId").asLong() : null;
            String orderSn = json.has("orderSn") ? json.get("orderSn").asText() : message;
            double payAmount = json.has("payAmount") ? json.get("payAmount").asDouble() : 0;

            if (userId != null) {
                String title = "订单支付成功";
                String content = String.format("您的订单 %s 已支付成功，支付金额 ¥%.2f，我们将尽快为您发货。", orderSn, payAmount);
                messageService.sendMessage(userId, title, content, 1, orderSn);
                log.info("已发送订单支付通知: userId={}, orderSn={}", userId, orderSn);
            }
        } catch (Exception e) {
            log.error("处理订单支付消息失败: {}", message, e);
        }
    }
}

/**
 * MQ消费者 - 监听通用推送消息
 * 消息格式: {"userId":1,"title":"标题","content":"内容","type":0,"relatedId":"xxx"}
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = MqConst.TOPIC_MSG_PUSH, consumerGroup = "maket-message-push")
class MessagePushConsumer implements RocketMQListener<String> {

    private final MessageService messageService;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void onMessage(String message) {
        log.info("收到推送消息: {}", message);
        try {
            JsonNode json = objectMapper.readTree(message);
            Long userId = json.get("userId").asLong();
            String title = json.get("title").asText();
            String content = json.get("content").asText();
            Integer type = json.has("type") ? json.get("type").asInt() : 0;
            String relatedId = json.has("relatedId") ? json.get("relatedId").asText() : null;

            messageService.sendMessage(userId, title, content, type, relatedId);
            log.info("已发送站内消息: userId={}, title={}", userId, title);
        } catch (Exception e) {
            log.error("处理推送消息失败: {}", message, e);
        }
    }
}
