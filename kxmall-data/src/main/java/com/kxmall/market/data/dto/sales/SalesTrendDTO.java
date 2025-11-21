package com.kxmall.market.data.dto.sales;

import lombok.Data;

import java.util.List;

/**
 * 销售趋势DTO
 * @author AI Assistant
 * @date 2023-10-05
 */
@Data
public class SalesTrendDTO {

    /**
     * 总销量
     */
    private Integer totalSales;

    /**
     * 平均销量
     */
    private Integer averageSales;

    /**
     * 销售趋势（正数表示上升，负数表示下降）
     */
    private Double trend;

    /**
     * 历史销售数据
     */
    private List<SalesHistoryDTO> historyData;
}
