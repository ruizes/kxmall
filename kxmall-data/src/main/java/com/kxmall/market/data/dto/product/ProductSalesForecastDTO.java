package com.kxmall.market.data.dto.product;

import lombok.Data;

import java.util.Date;

/**
 * 商品销售预测数据传输对象
 *
 * @author kaixin
 * @version 1.0
 * @date 2020/3/10
 */
@Data
public class ProductSalesForecastDTO {

    /**
     * 商品ID
     */
    private Long spuId;

    /**
     * 商品名称
     */
    private String spuName;

    /**
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 仓库名称
     */
    private String warehouseName;

    /**
     * 日期
     */
    private Date date;

    /**
     * 历史销量
     */
    private Integer historicalSales;

    /**
     * 预测销量
     */
    private Integer forecastSales;

    /**
     * 季节因素系数
     */
    private Double seasonFactor;

    /**
     * 促销因素系数
     */
    private Double promotionFactor;

    /**
     * 趋势因素系数
     */
    private Double trendFactor;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;
}
