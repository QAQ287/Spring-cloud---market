package com.maket.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.common.exception.BizException;
import com.maket.common.result.PageResult;
import com.maket.common.utils.UserContext;
import com.maket.product.entity.ProductAnswer;
import com.maket.product.entity.ProductQuestion;
import com.maket.product.mapper.ProductAnswerMapper;
import com.maket.product.mapper.ProductQuestionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 问答服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionService {

    private final ProductQuestionMapper questionMapper;
    private final ProductAnswerMapper answerMapper;

    /**
     * 提问
     */
    @Transactional
    public void askQuestion(ProductQuestion question) {
        Long userId = UserContext.requireUserId();
        question.setUserId(userId);
        if (Integer.valueOf(1).equals(question.getAnonymous())) {
            question.setUserName("匿名用户");
        } else {
            question.setUserName(question.getUserName() != null ? question.getUserName() : "用户" + userId);
        }
        question.setStatus(0); // 待审核
        question.setCreateTime(LocalDateTime.now());
        question.setUpdateTime(LocalDateTime.now());
        questionMapper.insert(question);
        log.info("用户提问: spuId={}, userId={}", question.getSpuId(), question.getUserId());
    }

    /**
     * 回答问题
     */
    @Transactional
    public void answerQuestion(Long questionId, Long userId, String content, Integer type) {
        ProductAnswer answer = new ProductAnswer();
        answer.setQuestionId(questionId);
        answer.setUserId(userId);
        answer.setContent(content);
        answer.setType(type);
        answer.setIsAccepted(0);
        answer.setCreateTime(LocalDateTime.now());
        answerMapper.insert(answer);

        // 更新问题状态为已回答
        ProductQuestion question = questionMapper.selectById(questionId);
        if (question != null) {
            question.setStatus(2); // 已回答
            question.setUpdateTime(LocalDateTime.now());
            questionMapper.updateById(question);
        }
        log.info("回答问题: questionId={}, userId={}", questionId, userId);
    }

    /**
     * 采纳回答
     */
    @Transactional
    public void acceptAnswer(Long answerId) {
        ProductAnswer answer = answerMapper.selectById(answerId);
        if (answer != null) {
            // 取消其他已采纳的回答
            answerMapper.update(new ProductAnswer(), new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<ProductAnswer>()
                    .eq(ProductAnswer::getQuestionId, answer.getQuestionId())
                    .set(ProductAnswer::getIsAccepted, 0));

            // 设置当前回答为已采纳
            answer.setIsAccepted(1);
            answerMapper.updateById(answer);

            // 更新问题状态为已解决
            ProductQuestion question = questionMapper.selectById(answer.getQuestionId());
            if (question != null) {
                question.setStatus(2);
                question.setUpdateTime(LocalDateTime.now());
                questionMapper.updateById(question);
            }
            log.info("采纳回答: answerId={}", answerId);
        }
    }

    /**
     * 获取商品问答列表
     */
    public PageResult<ProductQuestion> getQuestionList(Long spuId, int page, int size) {
        Page<ProductQuestion> pageObj = new Page<>(page, size);
        Page<ProductQuestion> result = questionMapper.selectBySpuId(spuId, pageObj);
        return PageResult.of(result);
    }

    /**
     * 获取问答详情（包含回复）
     */
    public Map<String, Object> getQuestionDetail(Long questionId) {
        Map<String, Object> result = new HashMap<>();
        ProductQuestion question = questionMapper.selectById(questionId);
        if (question != null) {
            result.put("question", question);
            result.put("answers", answerMapper.selectByQuestionId(questionId));
        }
        return result;
    }

    /**
     * 获取待审核问题列表
     */
    public List<ProductQuestion> getNeedReviewQuestions() {
        return questionMapper.selectNeedReview();
    }

    /**
     * 审核问题
     */
    @Transactional
    public void reviewQuestion(Long questionId, Integer status) {
        ProductQuestion question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new BizException("问题不存在");
        }
        question.setStatus(status);
        question.setUpdateTime(LocalDateTime.now());
        questionMapper.updateById(question);
        log.info("审核问题: questionId={}, status={}", questionId, status);
    }
}