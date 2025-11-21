package com.kxmall.market.data.dto.sales;

import lombok.Data;

/**
 * 销售历史DTO
 * @author AI Assistant
 * @date 2023-10-05
 */
@Data
public class SalesHistoryDTO {

    /**
     * 日期（yyyy-MM-dd）
     */
    private String date;

    /**
     * 实际销量
     */
    private Integer sales;
}
