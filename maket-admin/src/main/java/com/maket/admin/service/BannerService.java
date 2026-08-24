package com.maket.admin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.maket.admin.entity.Banner;
import com.maket.admin.mapper.BannerMapper;
import com.maket.common.cache.CacheEvict;
import com.maket.common.cache.Cacheable;
import com.maket.common.constant.RedisKeyConst;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 轮播图服务
 */
@Service
public class BannerService extends ServiceImpl<BannerMapper, Banner> {

    /**
     * 获取启用的Banner（前端展示用）
     * 缓存10分钟，Banner增删改时主动失效
     *
     * @param position 位置筛选，可选
     * @return Banner列表
     */
    @Cacheable(key = RedisKeyConst.HOME_BANNER, expire = 600, useParams = true)
    public List<Banner> getEnabledBanners(String position) {
        LocalDateTime now = LocalDateTime.now();
        return list(new LambdaQueryWrapper<Banner>()
                .eq(Banner::getStatus, 1)
                .eq(StrUtil.isNotBlank(position), Banner::getPosition, position)
                .le(Banner::getStartTime, now)
                .ge(Banner::getEndTime, now)
                .orderByAsc(Banner::getSort)
        );
    }

    /**
     * 保存或更新Banner
     *
     * @param banner Banner实体
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(keys = {RedisKeyConst.HOME_BANNER})
    public void saveBanner(Banner banner) {
        // 校验时间范围
        if (banner.getStartTime() != null && banner.getEndTime() != null) {
            if (banner.getEndTime().isBefore(banner.getStartTime())) {
                throw new IllegalArgumentException("结束时间必须大于开始时间");
            }
        }

        // 校验排序值
        if (banner.getSort() != null && banner.getSort() < 0) {
            throw new IllegalArgumentException("排序值必须大于等于0");
        }

        // 图片URL必填
        if (StrUtil.isBlank(banner.getImageUrl())) {
            throw new IllegalArgumentException("图片URL不能为空");
        }

        boolean result = saveOrUpdate(banner);
        if (!result) {
            throw new RuntimeException("保存或更新Banner失败");
        }
    }

    /**
     * 检查首页Banner数量限制
     *
     * @param position 位置
     * @return 是否超过限制
     */
    public boolean checkBannerLimit(String position) {
        if ("home".equals(position)) {
            Long count = count(new LambdaQueryWrapper<Banner>()
                    .eq(Banner::getPosition, position)
                    .eq(Banner::getStatus, 1));
            return count >= 10;
        }
        return false;
    }
}
