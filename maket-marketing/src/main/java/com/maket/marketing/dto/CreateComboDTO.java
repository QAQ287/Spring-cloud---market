package com.maket.marketing.dto;

import com.maket.marketing.entity.ComboActivity;
import com.maket.marketing.entity.ComboProduct;
import lombok.Data;

import java.util.List;

/**
 * 创建套餐活动请求
 */
@Data
public class CreateComboDTO {

    private ComboActivity combo;

    private List<ComboProduct> products;
}
