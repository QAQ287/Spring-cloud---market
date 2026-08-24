package com.maket.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.common.result.PageResult;
import com.maket.user.entity.MemberBenefit;
import com.maket.user.mapper.MemberBenefitMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 会员权益服务
 */
@Service
public class MemberBenefitService {

    private static final Logger log = LoggerFactory.getLogger(MemberBenefitService.class);

    private final MemberBenefitMapper benefitMapper;

    public MemberBenefitService(MemberBenefitMapper benefitMapper) {
        this.benefitMapper = benefitMapper;
    }

    /**
     * 添加权益配置
     */
    @Transactional(rollbackFor = Exception.class)
    public void addBenefit(MemberBenefit benefit) {
        benefit.setStatus(1);
        benefit.setCreateTime(LocalDateTime.now());
        benefit.setUpdateTime(LocalDateTime.now());
        benefitMapper.insert(benefit);
        log.info("添加会员权益: {}", benefit.getBenefitName());
    }

    /**
     * 更新权益配置
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateBenefit(MemberBenefit benefit) {
        benefit.setUpdateTime(LocalDateTime.now());
        benefitMapper.updateById(benefit);
        log.info("更新会员权益: {}", benefit.getBenefitName());
    }

    /**
     * 删除权益配置
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteBenefit(Long id) {
        benefitMapper.deleteById(id);
        log.info("删除会员权益: {}", id);
    }

    /**
     * 获取权益列表
     */
    public PageResult<MemberBenefit> getBenefitList(int page, int size, Integer level) {
        Page<MemberBenefit> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<MemberBenefit> wrapper = new LambdaQueryWrapper<>();
        if (level != null) {
            wrapper.eq(MemberBenefit::getLevel, level);
        }
        Page<MemberBenefit> result = benefitMapper.selectPage(pageObj, wrapper);
        return PageResult.of(result);
    }

    /**
     * 获取指定等级的权益列表
     */
    public List<MemberBenefit> getBenefitsByLevel(Integer level) {
        return benefitMapper.selectByLevel(level);
    }

    /**
     * 获取用户当前等级的权益
     */
    public Map<String, Object> getUserBenefits(Long userId, com.maket.user.entity.User user) {
        Map<String, Object> result = new HashMap<>();
        if (user != null) {
            List<MemberBenefit> benefits = benefitMapper.selectByLevel(user.getLevel());
            result.put("level", user.getLevel());
            result.put("points", user.getPoints());
            result.put("benefits", benefits);
        }
        return result;
    }

    /**
     * 获取权益详情
     */
    public MemberBenefit getBenefitById(Long id) {
        return benefitMapper.selectById(id);
    }
}