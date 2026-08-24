package com.maket.common.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 省市区树节点
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegionTreeNode {

    /**
     * 编码
     */
    private String value;

    /**
     * 名称
     */
    private String label;

    /**
     * 子节点
     */
    private List<RegionTreeNode> children;

    public RegionTreeNode(String value, String label) {
        this.value = value;
        this.label = label;
    }
}
