package com.maket.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.common.exception.BizException;
import com.maket.common.result.PageResult;
import com.maket.product.entity.ContentAudit;
import com.maket.product.entity.ProductSpu;
import com.maket.product.mapper.ContentAuditMapper;
import com.maket.product.mapper.ProductSpuMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 内容审核服务
 * - 商品发布 → 自动落审核表，待审核通过后才上架
 * - 运营端审核 → 联动更新商品状态
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final ContentAuditMapper auditMapper;
    private final ProductSpuMapper spuMapper;

    /**
     * 创建审核记录（业务方法内部调用，不直接对外）
     */
    @Transactional
    public void createAudit(String targetType, Long targetId, String content, Long storeId, Long submitterId) {
        ContentAudit audit = new ContentAudit();
        audit.setTargetType(targetType);
        audit.setTargetId(targetId);
        audit.setContent(content);
        audit.setStoreId(storeId);
        audit.setSubmitterId(submitterId);
        audit.setStatus(0); // 待审核
        audit.setCreateTime(LocalDateTime.now());
        auditMapper.insert(audit);
        log.info("创建审核记录: type={}, targetId={}, storeId={}, submitterId={}",
                targetType, targetId, storeId, submitterId);
    }

    /**
     * 审核通过 → 联动业务状态
     * - product: 商品 status 2(待审核) → 1(上架)
     */
    @Transactional
    public void passAudit(Long id, String auditor) {
        ContentAudit audit = auditMapper.selectById(id);
        if (audit == null) {
            throw new BizException("审核记录不存在");
        }
        if (audit.getStatus() != 0) {
            throw new BizException("该记录已处理，无需重复审核");
        }
        audit.setStatus(1);
        audit.setAuditor(auditor);
        audit.setAuditTime(LocalDateTime.now());
        auditMapper.updateById(audit);

        // 联动业务对象
        String type = audit.getTargetType();
        Long targetId = audit.getTargetId();
        if ("product".equals(type)) {
            ProductSpu spu = spuMapper.selectById(targetId);
            if (spu != null && Integer.valueOf(2).equals(spu.getStatus())) {
                spu.setStatus(1); // 上架
                spuMapper.updateById(spu);
                log.info("商品审核通过上架: spuId={}", targetId);
            }
        }
        log.info("审核通过: id={}, type={}, targetId={}", id, type, targetId);
    }

    /**
     * 审核拒绝 → 联动业务状态
     * - product: 商品 status 2(待审核) → 3(审核拒绝)
     */
    @Transactional
    public void rejectAudit(Long id, String auditor, String reason) {
        ContentAudit audit = auditMapper.selectById(id);
        if (audit == null) {
            throw new BizException("审核记录不存在");
        }
        if (audit.getStatus() != 0) {
            throw new BizException("该记录已处理，无需重复审核");
        }
        audit.setStatus(2);
        audit.setRejectReason(reason);
        audit.setAuditor(auditor);
        audit.setAuditTime(LocalDateTime.now());
        auditMapper.updateById(audit);

        String type = audit.getTargetType();
        Long targetId = audit.getTargetId();
        if ("product".equals(type)) {
            ProductSpu spu = spuMapper.selectById(targetId);
            if (spu != null && Integer.valueOf(2).equals(spu.getStatus())) {
                spu.setStatus(3); // 审核拒绝
                spuMapper.updateById(spu);
                log.info("商品审核拒绝下架: spuId={}", targetId);
            }
        }
        log.info("审核拒绝: id={}, type={}, targetId={}, reason={}", id, type, targetId, reason);
    }

    /**
     * 获取待审核列表
     */
    public PageResult<ContentAudit> getPendingList(int page, int size, String targetType) {
        Page<ContentAudit> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<ContentAudit> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ContentAudit::getStatus, 0);
        if (targetType != null && !targetType.isEmpty()) {
            wrapper.eq(ContentAudit::getTargetType, targetType);
        }
        wrapper.orderByDesc(ContentAudit::getCreateTime);
        Page<ContentAudit> result = auditMapper.selectPage(pageObj, wrapper);
        return PageResult.of(result);
    }

    /**
     * 获取审核记录
     */
    public ContentAudit getAuditById(Long id) {
        return auditMapper.selectById(id);
    }

    /**
     * 获取对象的最新审核记录
     */
    public ContentAudit getAuditByTarget(String targetType, Long targetId) {
        return auditMapper.selectOne(new LambdaQueryWrapper<ContentAudit>()
                .eq(ContentAudit::getTargetType, targetType)
                .eq(ContentAudit::getTargetId, targetId)
                .orderByDesc(ContentAudit::getCreateTime)
                .last("LIMIT 1"));
    }
}
