package com.maket.search.document;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.*;

import java.math.BigDecimal;

/**
 * 商品ES文档
 */
@Data
@Document(indexName = "product_index")
@Setting(settingPath = "/es-settings.json")
public class ProductDocument {

    @Id
    private Long id;

    @MultiField(
            mainField = @Field(type = FieldType.Text, analyzer = "smartcn"),
            otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword)
    )
    private String name;

    @Field(type = FieldType.Text, analyzer = "smartcn")
    private String subtitle;

    @Field(type = FieldType.Keyword)
    private Long categoryId;

    @Field(type = FieldType.Keyword)
    private String categoryName;

    @Field(type = FieldType.Keyword)
    private Long brandId;

    @Field(type = FieldType.Keyword)
    private String brandName;

    @Field(type = FieldType.Keyword)
    private Long storeId;

    @Field(type = FieldType.Keyword)
    private String storeName;

    @Field(type = FieldType.Keyword)
    private String mainImage;

    @Field(type = FieldType.Scaled_Float, scalingFactor = 100)
    private BigDecimal price;

    @Field(type = FieldType.Integer)
    private Integer sales;

    @Field(type = FieldType.Integer)
    private Integer status;

    @Field(type = FieldType.Integer)
    private Integer isRecommend;

    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second_millis)
    private String createTime;

    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second_millis)
    private String updateTime;
}
