package com.maket.common.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.common.entity.RegionCity;
import com.maket.common.entity.RegionDistrict;
import com.maket.common.entity.RegionProvince;
import com.maket.common.mapper.RegionCityMapper;
import com.maket.common.mapper.RegionDistrictMapper;
import com.maket.common.mapper.RegionProvinceMapper;
import com.maket.common.vo.RegionTreeNode;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 省市区服务
 */
@Service
@RequiredArgsConstructor
public class RegionService {

    private final RegionProvinceMapper provinceMapper;
    private final RegionCityMapper cityMapper;
    private final RegionDistrictMapper districtMapper;

    /**
     * 获取省市区树形数据（缓存）
     */
    @Cacheable(value = "region", key = "'tree'")
    public List<RegionTreeNode> getRegionTree() {
        List<RegionTreeNode> result = new ArrayList<>();

        // 获取所有省份
        List<RegionProvince> provinces = provinceMapper.selectList(null);

        for (RegionProvince province : provinces) {
            RegionTreeNode provinceNode = new RegionTreeNode(province.getCode(), province.getName());

            // 获取该省的所有城市
            List<RegionCity> cities = cityMapper.selectList(
                    new LambdaQueryWrapper<RegionCity>().eq(RegionCity::getProvinceCode, province.getCode()));

            List<RegionTreeNode> cityNodes = new ArrayList<>();
            for (RegionCity city : cities) {
                RegionTreeNode cityNode = new RegionTreeNode(city.getCode(), city.getName());

                // 获取该城市的所有区县
                List<RegionDistrict> districts = districtMapper.selectList(
                        new LambdaQueryWrapper<RegionDistrict>().eq(RegionDistrict::getCityCode, city.getCode()));

                List<RegionTreeNode> districtNodes = new ArrayList<>();
                for (RegionDistrict district : districts) {
                    districtNodes.add(new RegionTreeNode(district.getCode(), district.getName()));
                }
                cityNode.setChildren(districtNodes);
                cityNodes.add(cityNode);
            }
            provinceNode.setChildren(cityNodes);
            result.add(provinceNode);
        }

        return result;
    }

    /**
     * 根据编码获取名称
     */
    public String getRegionName(String code) {
        // 先查省份
        RegionProvince province = provinceMapper.selectOne(
                new LambdaQueryWrapper<RegionProvince>().eq(RegionProvince::getCode, code));
        if (province != null) {
            return province.getName();
        }

        // 查城市
        RegionCity city = cityMapper.selectOne(
                new LambdaQueryWrapper<RegionCity>().eq(RegionCity::getCode, code));
        if (city != null) {
            return city.getName();
        }

        // 查区县
        RegionDistrict district = districtMapper.selectOne(
                new LambdaQueryWrapper<RegionDistrict>().eq(RegionDistrict::getCode, code));
        if (district != null) {
            return district.getName();
        }

        return null;
    }

    /**
     * 校验地址是否有效
     *
     * @param provinceCode 省份编码
     * @param cityCode     城市编码
     * @param districtCode 区县编码
     * @return 是否有效
     */
    public boolean validateRegion(String provinceCode, String cityCode, String districtCode) {
        // 校验省份存在
        RegionProvince province = provinceMapper.selectOne(
                new LambdaQueryWrapper<RegionProvince>().eq(RegionProvince::getCode, provinceCode));
        if (province == null) {
            return false;
        }

        // 校验城市存在且属于该省
        RegionCity city = cityMapper.selectOne(
                new LambdaQueryWrapper<RegionCity>()
                        .eq(RegionCity::getCode, cityCode)
                        .eq(RegionCity::getProvinceCode, provinceCode));
        if (city == null) {
            return false;
        }

        // 校验区县存在且属于该城市
        RegionDistrict district = districtMapper.selectOne(
                new LambdaQueryWrapper<RegionDistrict>()
                        .eq(RegionDistrict::getCode, districtCode)
                        .eq(RegionDistrict::getCityCode, cityCode));
        return district != null;
    }

    /**
     * 获取完整地址名称
     */
    public String getFullRegionName(String provinceCode, String cityCode, String districtCode) {
        StringBuilder sb = new StringBuilder();

        String provinceName = getRegionName(provinceCode);
        if (provinceName != null) {
            sb.append(provinceName);
        }

        String cityName = getRegionName(cityCode);
        if (cityName != null) {
            sb.append(cityName);
        }

        String districtName = getRegionName(districtCode);
        if (districtName != null) {
            sb.append(districtName);
        }

        return sb.toString();
    }
}
