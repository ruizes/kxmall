package com.kxmall.market.biz.service.product;

import com.kxmall.market.data.dto.product.ProductSalesForecastDTO;
import com.kxmall.market.data.mapper.OrderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import javax.annotation.Resource;
import java.util.*;

/**
 * 商品销售预测服务实现类
 *
 * @author kaixin
 * @version 1.0
 * @date 2020/3/10
 */
@Service
public class ProductSalesForecastServiceImpl implements ProductSalesForecastService {

    private static final Logger logger = LoggerFactory.getLogger(ProductSalesForecastServiceImpl.class);

    @Resource
    private OrderMapper orderMapper;

    /**
     * 预测单个商品未来指定天数的销量
     *
     * @param spuId 商品ID
     * @param days 预测天数
     * @return 商品销量预测结果
     */
    @Override
    public List<ProductSalesForecastDTO> forecastProductSales(Long spuId, Integer days) {
        if (ObjectUtils.isEmpty(spuId)) {
            throw new IllegalArgumentException("商品ID为空");
        }

        if (ObjectUtils.isEmpty(days) || days <= 0) {
            throw new IllegalArgumentException("预测天数必须大于0");
        }

        // 获取商品最近30天的历史销量数据
        Date endDate = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(endDate);
        calendar.add(Calendar.DAY_OF_MONTH, -30);
        Date startDate = calendar.getTime();

        List<ProductSalesForecastDTO> historyData = getProductSalesHistory(spuId, startDate, endDate);

        // 计算历史平均销量
        int averageSales = calculateAverageSales(historyData);

        // 预测未来指定天数的销量
        List<ProductSalesForecastDTO> forecastData = new ArrayList<>();
        for (int i = 1; i <= days; i++) {
            calendar.setTime(endDate);
            calendar.add(Calendar.DAY_OF_MONTH, i);
            Date forecastDate = calendar.getTime();

            // 计算季节因素系数
            double seasonFactor = calculateSeasonFactor(forecastDate);

            // 计算促销因素系数
            double promotionFactor = calculatePromotionFactor(spuId, forecastDate);

            // 计算趋势因素系数
            double trendFactor = calculateTrendFactor(historyData);

            // 计算预测销量
            int forecastSales = (int) Math.round(averageSales * seasonFactor * promotionFactor * trendFactor);

            // 创建预测结果对象
            ProductSalesForecastDTO forecastDTO = new ProductSalesForecastDTO();
            forecastDTO.setSpuId(spuId);
            forecastDTO.setDate(forecastDate);
            forecastDTO.setForecastSales(forecastSales);
            forecastDTO.setSeasonFactor(seasonFactor);
            forecastDTO.setPromotionFactor(promotionFactor);
            forecastDTO.setTrendFactor(trendFactor);
            forecastDTO.setCreateTime(new Date());
            forecastDTO.setUpdateTime(new Date());

            forecastData.add(forecastDTO);
        }

        logger.info("商品ID：{} 未来{}天销量预测完成", spuId, days);

        return forecastData;
    }

    /**
     * 预测多个商品未来指定天数的销量
     *
     * @param spuIds 商品ID列表
     * @param days 预测天数
     * @return 商品销量预测结果列表
     */
    @Override
    public List<ProductSalesForecastDTO> forecastProductsSales(List<Long> spuIds, Integer days) {
        if (ObjectUtils.isEmpty(spuIds)) {
            throw new IllegalArgumentException("商品ID列表为空");
        }

        if (ObjectUtils.isEmpty(days) || days <= 0) {
            throw new IllegalArgumentException("预测天数必须大于0");
        }

        List<ProductSalesForecastDTO> forecastData = new ArrayList<>();
        for (Long spuId : spuIds) {
            forecastData.addAll(forecastProductSales(spuId, days));
        }

        return forecastData;
    }

    /**
     * 预测指定仓库单个商品未来指定天数的销量
     *
     * @param spuId 商品ID
     * @param warehouseId 仓库ID
     * @param days 预测天数
     * @return 商品销量预测结果
     */
    @Override
    public List<ProductSalesForecastDTO> forecastProductSalesByWarehouse(Long spuId, Long warehouseId, Integer days) {
        // 暂时实现为调用forecastProductSales方法，后续可以根据仓库维度进行优化
        return forecastProductSales(spuId, days);
    }

    /**
     * 预测指定仓库多个商品未来指定天数的销量
     *
     * @param spuIds 商品ID列表
     * @param warehouseId 仓库ID
     * @param days 预测天数
     * @return 商品销量预测结果列表
     */
    @Override
    public List<ProductSalesForecastDTO> forecastProductsSalesByWarehouse(List<Long> spuIds, Long warehouseId, Integer days) {
        // 暂时实现为调用forecastProductsSales方法，后续可以根据仓库维度进行优化
        return forecastProductsSales(spuIds, days);
    }

    /**
     * 获取商品历史销量数据
     *
     * @param spuId 商品ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 商品历史销量数据
     */
    @Override
    public List<ProductSalesForecastDTO> getProductSalesHistory(Long spuId, Date startDate, Date endDate) {
        if (ObjectUtils.isEmpty(spuId)) {
            throw new IllegalArgumentException("商品ID为空");
        }

        if (ObjectUtils.isEmpty(startDate)) {
            throw new IllegalArgumentException("开始日期为空");
        }

        if (ObjectUtils.isEmpty(endDate)) {
            throw new IllegalArgumentException("结束日期为空");
        }

        if (startDate.after(endDate)) {
            throw new IllegalArgumentException("开始日期不能晚于结束日期");
        }

        // 这里需要实现从数据库获取商品历史销量数据的逻辑
        // 暂时返回模拟数据
        List<ProductSalesForecastDTO> historyData = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(startDate);

        while (calendar.getTime().before(endDate) || calendar.getTime().equals(endDate)) {
            ProductSalesForecastDTO historyDTO = new ProductSalesForecastDTO();
            historyDTO.setSpuId(spuId);
            historyDTO.setDate(calendar.getTime());
            historyDTO.setHistoricalSales((int) (Math.random() * 100) + 10); // 模拟销量数据
            historyDTO.setCreateTime(new Date());
            historyDTO.setUpdateTime(new Date());

            historyData.add(historyDTO);
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        return historyData;
    }

    /**
     * 获取指定仓库商品历史销量数据
     *
     * @param spuId 商品ID
     * @param warehouseId 仓库ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 商品历史销量数据
     */
    @Override
    public List<ProductSalesForecastDTO> getProductSalesHistoryByWarehouse(Long spuId, Long warehouseId, Date startDate, Date endDate) {
        // 暂时实现为调用getProductSalesHistory方法，后续可以根据仓库维度进行优化
        return getProductSalesHistory(spuId, startDate, endDate);
    }

    /**
     * 计算历史平均销量
     *
     * @param historyData 历史销量数据
     * @return 平均销量
     */
    private int calculateAverageSales(List<ProductSalesForecastDTO> historyData) {
        if (ObjectUtils.isEmpty(historyData)) {
            return 0;
        }

        int totalSales = 0;
        for (ProductSalesForecastDTO historyDTO : historyData) {
            totalSales += Optional.ofNullable(historyDTO.getHistoricalSales()).orElse(0);
        }

        return totalSales / historyData.size();
    }

    /**
     * 计算季节因素系数
     *
     * @param date 日期
     * @return 季节因素系数
     */
    private double calculateSeasonFactor(Date date) {
        // 这里需要实现季节因素系数的计算逻辑
        // 暂时根据月份返回不同的系数
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int month = calendar.get(Calendar.MONTH) + 1;

        // 假设1-3月是旺季，系数1.2；4-6月是淡季，系数0.8；7-9月是旺季，系数1.3；10-12月是旺季，系数1.1
        if (month >= 1 && month <= 3) {
            return 1.2;
        } else if (month >= 4 && month <= 6) {
            return 0.8;
        } else if (month >= 7 && month <= 9) {
            return 1.3;
        } else {
            return 1.1;
        }
    }

    /**
     * 计算促销因素系数
     *
     * @param spuId 商品ID
     * @param date 日期
     * @return 促销因素系数
     */
    private double calculatePromotionFactor(Long spuId, Date date) {
        // 这里需要实现促销因素系数的计算逻辑
        // 暂时返回1.0，表示没有促销
        return 1.0;
    }

    /**
     * 计算趋势因素系数
     *
     * @param historyData 历史销量数据
     * @return 趋势因素系数
     */
    private double calculateTrendFactor(List<ProductSalesForecastDTO> historyData) {
        if (ObjectUtils.isEmpty(historyData) || historyData.size() < 2) {
            return 1.0;
        }

        // 计算销量趋势，这里使用简单的线性回归
        int n = historyData.size();
        double sumX = 0.0;
        double sumY = 0.0;
        double sumXY = 0.0;
        double sumX2 = 0.0;

        for (int i = 0; i < n; i++) {
            double x = i + 1;
            double y = Optional.ofNullable(historyData.get(i).getHistoricalSales()).orElse(0);

            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
        }

        // 计算斜率
        double slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);

        // 计算趋势系数，假设斜率在-5到5之间，系数在0.8到1.2之间
        double trendFactor = 1.0 + (slope / 25.0);

        // 确保系数在0.5到1.5之间
        return Math.max(0.5, Math.min(1.5, trendFactor));
    }
}
