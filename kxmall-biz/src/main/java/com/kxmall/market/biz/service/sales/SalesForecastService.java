package com.kxmall.market.biz.service.sales;

import com.kxmall.market.data.dto.sales.SalesForecastDTO;
import com.kxmall.market.data.dto.sales.SalesHistoryDTO;
import com.kxmall.market.data.dto.sales.SalesTrendDTO;

import java.util.Date;
import java.util.List;

/**
 * 销售预测服务接口
 * @author AI Assistant
 * @date 2023-10-05
 */
public interface SalesForecastService {

    /**
     * 获取商品销售历史数据
     * @param spuId 商品ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 销售历史数据列表
     */
    List<SalesHistoryDTO> getSalesHistory(Long spuId, Date startDate, Date endDate);

    /**
     * 预测商品未来销量
     * @param spuId 商品ID
     * @param days 预测天数
     * @return 销售预测数据列表
     */
    List<SalesForecastDTO> forecastSales(Long spuId, int days);

    /**
     * 获取商品销售趋势
     * @param spuId 商品ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 销售趋势数据
     */
    SalesTrendDTO getSalesTrend(Long spuId, Date startDate, Date endDate);

    /**
     * 获取分类销售预测
     * @param categoryId 分类ID
     * @param days 预测天数
     * @return 分类销售预测数据列表
     */
    List<SalesForecastDTO> forecastCategorySales(Long categoryId, int days);

    /**
     * 获取仓库销售预测
     * @param storeId 仓库ID
     * @param days 预测天数
     * @return 仓库销售预测数据列表
     */
    List<SalesForecastDTO> forecastStoreSales(Long storeId, int days);
}
