package com.kxmall.market.data.dto.sales;

import lombok.Data;

/**
 * 销售预测DTO
 * @author AI Assistant
 * @date 2023-10-05
 */
@Data
public class SalesForecastDTO {

    /**
     * 日期（yyyy-MM-dd）
     */
    private String date;

    /**
     * 预测销量
     */
    private Integer forecastSales;

    /**
     * 置信度（0-1之间）
     */
    private Double confidenceLevel;
}
