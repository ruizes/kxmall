package com.kxmall.market.biz.service.product;

import com.kxmall.market.data.dto.product.ProductSalesForecastDTO;

import java.util.Date;
import java.util.List;

/**
 * 商品销售预测服务接口
 *
 * @author kaixin
 * @version 1.0
 * @date 2020/3/10
 */
public interface ProductSalesForecastService {

    /**
     * 预测单个商品未来指定天数的销量
     *
     * @param spuId 商品ID
     * @param days 预测天数
     * @return 商品销量预测结果
     */
    List<ProductSalesForecastDTO> forecastProductSales(Long spuId, Integer days);

    /**
     * 预测多个商品未来指定天数的销量
     *
     * @param spuIds 商品ID列表
     * @param days 预测天数
     * @return 商品销量预测结果列表
     */
    List<ProductSalesForecastDTO> forecastProductsSales(List<Long> spuIds, Integer days);

    /**
     * 预测指定仓库单个商品未来指定天数的销量
     *
     * @param spuId 商品ID
     * @param warehouseId 仓库ID
     * @param days 预测天数
     * @return 商品销量预测结果
     */
    List<ProductSalesForecastDTO> forecastProductSalesByWarehouse(Long spuId, Long warehouseId, Integer days);

    /**
     * 预测指定仓库多个商品未来指定天数的销量
     *
     * @param spuIds 商品ID列表
     * @param warehouseId 仓库ID
     * @param days 预测天数
     * @return 商品销量预测结果列表
     */
    List<ProductSalesForecastDTO> forecastProductsSalesByWarehouse(List<Long> spuIds, Long warehouseId, Integer days);

    /**
     * 获取商品历史销量数据
     *
     * @param spuId 商品ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 商品历史销量数据
     */
    List<ProductSalesForecastDTO> getProductSalesHistory(Long spuId, Date startDate, Date endDate);

    /**
     * 获取指定仓库商品历史销量数据
     *
     * @param spuId 商品ID
     * @param warehouseId 仓库ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 商品历史销量数据
     */
    List<ProductSalesForecastDTO> getProductSalesHistoryByWarehouse(Long spuId, Long warehouseId, Date startDate, Date endDate);
}
