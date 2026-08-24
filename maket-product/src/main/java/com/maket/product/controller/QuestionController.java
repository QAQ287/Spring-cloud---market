package com.maket.product.controller;

import com.maket.product.entity.ProductQuestion;
import com.maket.product.service.QuestionService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 问答控制器
 */
@Tag(name = "商品问答")
@RestController
@RequestMapping("/question")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    @Operation(summary = "提问")
    @PostMapping("/ask")
    public R<Void> askQuestion(@Valid @RequestBody ProductQuestion question) {
        questionService.askQuestion(question);
        return R.ok();
    }

    @Operation(summary = "回答问题")
    @PostMapping("/answer")
    public R<Void> answerQuestion(
            @RequestParam("questionId") Long questionId,
            @RequestParam("userId") Long userId,
            @RequestParam("content") String content,
            @RequestParam(value = "type", defaultValue = "1") Integer type) {
        questionService.answerQuestion(questionId, userId, content, type);
        return R.ok();
    }

    @Operation(summary = "采纳回答")
    @PostMapping("/accept/{answerId}")
    public R<Void> acceptAnswer(@PathVariable("answerId") Long answerId) {
        questionService.acceptAnswer(answerId);
        return R.ok();
    }

    @Operation(summary = "获取商品问答列表")
    @GetMapping("/list")
    public R<PageResult<ProductQuestion>> getQuestionList(
            @RequestParam("spuId") Long spuId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return R.ok(questionService.getQuestionList(spuId, page, size));
    }

    @Operation(summary = "获取问答详情")
    @GetMapping("/detail/{questionId}")
    public R<Map<String, Object>> getQuestionDetail(@PathVariable("questionId") Long questionId) {
        return R.ok(questionService.getQuestionDetail(questionId));
    }

    @Operation(summary = "获取待审核问题")
    @GetMapping("/review/list")
    public R<List<ProductQuestion>> getNeedReviewQuestions() {
        return R.ok(questionService.getNeedReviewQuestions());
    }

    @Operation(summary = "审核问题")
    @PostMapping("/review/{questionId}")
    public R<Void> reviewQuestion(@PathVariable("questionId") Long questionId, @RequestParam("status") Integer status) {
        questionService.reviewQuestion(questionId, status);
        return R.ok();
    }
}