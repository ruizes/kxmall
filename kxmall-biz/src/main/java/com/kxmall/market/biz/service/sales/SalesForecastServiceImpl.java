package com.kxmall.market.biz.service.sales;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.kxmall.market.data.domain.OrderDO;
import com.kxmall.market.data.domain.OrderSkuDO;
import com.kxmall.market.data.domain.SpuDO;
import com.kxmall.market.data.dto.sales.SalesForecastDTO;
import com.kxmall.market.data.dto.sales.SalesHistoryDTO;
import com.kxmall.market.data.dto.sales.SalesTrendDTO;
import com.kxmall.market.data.enums.OrderStatusType;
import com.kxmall.market.data.mapper.OrderMapper;
import com.kxmall.market.data.mapper.OrderSkuMapper;
import com.kxmall.market.data.mapper.SpuMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 销售预测服务实现类
 * @author AI Assistant
 * @date 2023-10-05
 */
@Service
public class SalesForecastServiceImpl implements SalesForecastService {

    @Autowired
    private OrderSkuMapper orderSkuMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private SpuMapper spuMapper;

    /**
     * 获取商品销售历史数据
     * @param spuId 商品ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 销售历史数据列表
     */
    @Override
    public List<SalesHistoryDTO> getSalesHistory(Long spuId, Date startDate, Date endDate) {
        // 查询订单商品数据
        EntityWrapper<OrderSkuDO> wrapper = new EntityWrapper<>();
        wrapper.eq("spu_id", spuId);
        wrapper.between("gmt_create", startDate, endDate);
        List<OrderSkuDO> orderSkuList = orderSkuMapper.selectList(wrapper);

        if (CollectionUtils.isEmpty(orderSkuList)) {
            return new ArrayList<>();
        }

        // 按日期分组统计销量
        Map<String, Integer> salesByDate = orderSkuList.stream()
                .collect(Collectors.groupingBy(
                        orderSku -> formatDate(orderSku.getGmtCreate()),
                        Collectors.summingInt(OrderSkuDO::getNum)
                ));

        // 转换为SalesHistoryDTO列表
        List<SalesHistoryDTO> salesHistoryList = new ArrayList<>();
        salesByDate.forEach((dateStr, sales) -> {
            SalesHistoryDTO dto = new SalesHistoryDTO();
            dto.setDate(dateStr);
            dto.setSales(sales);
            salesHistoryList.add(dto);
        });

        // 按日期排序
        salesHistoryList.sort(Comparator.comparing(SalesHistoryDTO::getDate));

        return salesHistoryList;
    }

    /**
     * 预测商品未来销量
     * @param spuId 商品ID
     * @param days 预测天数
     * @return 销售预测数据列表
     */
    @Override
    public List<SalesForecastDTO> forecastSales(Long spuId, int days) {
        // 获取过去30天的销售历史数据
        Calendar calendar = Calendar.getInstance();
        Date endDate = calendar.getTime();
        calendar.add(Calendar.DAY_OF_MONTH, -30);
        Date startDate = calendar.getTime();

        List<SalesHistoryDTO> salesHistoryList = getSalesHistory(spuId, startDate, endDate);

        if (CollectionUtils.isEmpty(salesHistoryList)) {
            // 如果没有历史数据，返回默认预测
            return generateDefaultForecast(days);
        }

        // 计算历史平均销量
        double averageSales = salesHistoryList.stream()
                .mapToInt(SalesHistoryDTO::getSales)
                .average()
                .orElse(0.0);

        // 计算销量标准差（用于衡量销量波动）
        double standardDeviation = calculateStandardDeviation(salesHistoryList, averageSales);

        // 考虑季节因素（简单示例：周末销量可能更高）
        List<SalesForecastDTO> forecastList = new ArrayList<>();
        Calendar forecastCalendar = Calendar.getInstance();

        for (int i = 1; i <= days; i++) {
            forecastCalendar.add(Calendar.DAY_OF_MONTH, 1);
            Date forecastDate = forecastCalendar.getTime();
            String dateStr = formatDate(forecastDate);

            // 基础预测销量
            double baseForecast = averageSales;

            // 季节因素调整
            int dayOfWeek = forecastCalendar.get(Calendar.DAY_OF_WEEK);
            if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
                // 周末销量增加20%
                baseForecast *= 1.2;
            }

            // 随机波动（基于历史标准差）
            double randomFactor = 1 + (Math.random() - 0.5) * standardDeviation / averageSales;
            double forecastSales = baseForecast * randomFactor;

            // 确保销量为非负数
            forecastSales = Math.max(0, forecastSales);

            // 创建预测DTO
            SalesForecastDTO dto = new SalesForecastDTO();
            dto.setDate(dateStr);
            dto.setForecastSales((int) Math.round(forecastSales));
            dto.setConfidenceLevel(calculateConfidenceLevel(standardDeviation, averageSales));

            forecastList.add(dto);
        }

        return forecastList;
    }

    /**
     * 获取商品销售趋势
     * @param spuId 商品ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 销售趋势数据
     */
    @Override
    public SalesTrendDTO getSalesTrend(Long spuId, Date startDate, Date endDate) {
        List<SalesHistoryDTO> salesHistoryList = getSalesHistory(spuId, startDate, endDate);

        if (CollectionUtils.isEmpty(salesHistoryList)) {
            return new SalesTrendDTO();
        }

        // 计算总销量
        int totalSales = salesHistoryList.stream()
                .mapToInt(SalesHistoryDTO::getSales)
                .sum();

        // 计算平均销量
        double averageSales = totalSales / (double) salesHistoryList.size();

        // 计算销量趋势（简单线性回归）
        double trend = calculateSalesTrend(salesHistoryList);

        // 创建趋势DTO
        SalesTrendDTO trendDTO = new SalesTrendDTO();
        trendDTO.setTotalSales(totalSales);
        trendDTO.setAverageSales((int) Math.round(averageSales));
        trendDTO.setTrend(trend);
        trendDTO.setHistoryData(salesHistoryList);

        return trendDTO;
    }

    /**
     * 获取分类销售预测
     * @param categoryId 分类ID
     * @param days 预测天数
     * @return 分类销售预测数据列表
     */
    @Override
    public List<SalesForecastDTO> forecastCategorySales(Long categoryId, int days) {
        // 查询分类下的所有商品
        EntityWrapper<SpuDO> spuWrapper = new EntityWrapper<>();
        spuWrapper.eq("category_id", categoryId);
        List<SpuDO> spuList = spuMapper.selectList(spuWrapper);

        if (CollectionUtils.isEmpty(spuList)) {
            return generateDefaultForecast(days);
        }

        // 预测每个商品的销量，然后汇总
        Map<String, Integer> categoryForecast = new HashMap<>();

        for (SpuDO spu : spuList) {
            List<SalesForecastDTO> spuForecast = forecastSales(spu.getId(), days);
            for (SalesForecastDTO dto : spuForecast) {
                categoryForecast.merge(dto.getDate(), dto.getForecastSales(), Integer::sum);
            }
        }

        // 转换为SalesForecastDTO列表
        List<SalesForecastDTO> forecastList = new ArrayList<>();
        categoryForecast.forEach((dateStr, sales) -> {
            SalesForecastDTO dto = new SalesForecastDTO();
            dto.setDate(dateStr);
            dto.setForecastSales(sales);
            dto.setConfidenceLevel(0.8); // 默认置信度80%
            forecastList.add(dto);
        });

        // 按日期排序
        forecastList.sort(Comparator.comparing(SalesForecastDTO::getDate));

        return forecastList;
    }

    /**
     * 获取仓库销售预测
     * @param storeId 仓库ID
     * @param days 预测天数
     * @return 仓库销售预测数据列表
     */
    @Override
    public List<SalesForecastDTO> forecastStoreSales(Long storeId, int days) {
        // 查询仓库下的所有订单商品
        EntityWrapper<OrderDO> orderWrapper = new EntityWrapper<>();
        orderWrapper.eq("store_id", storeId);
        orderWrapper.in("status", Arrays.asList(
                OrderStatusType.COMPLETE.getCode(),
                OrderStatusType.WAIT_APPRAISE.getCode()
        ));
        List<OrderDO> orderList = orderMapper.selectList(orderWrapper);

        if (CollectionUtils.isEmpty(orderList)) {
            return generateDefaultForecast(days);
        }

        // 获取订单号列表
        List<String> orderNos = orderList.stream()
                .map(OrderDO::getOrderNo)
                .collect(Collectors.toList());

        // 查询订单商品数据
        EntityWrapper<OrderSkuDO> orderSkuWrapper = new EntityWrapper<>();
        orderSkuWrapper.in("order_no", orderNos);
        List<OrderSkuDO> orderSkuList = orderSkuMapper.selectList(orderSkuWrapper);

        if (CollectionUtils.isEmpty(orderSkuList)) {
            return generateDefaultForecast(days);
        }

        // 按日期分组统计销量
        Map<String, Integer> salesByDate = orderSkuList.stream()
                .collect(Collectors.groupingBy(
                        orderSku -> formatDate(orderSku.getGmtCreate()),
                        Collectors.summingInt(OrderSkuDO::getNum)
                ));

        // 转换为SalesHistoryDTO列表
        List<SalesHistoryDTO> salesHistoryList = new ArrayList<>();
        salesByDate.forEach((dateStr, sales) -> {
            SalesHistoryDTO dto = new SalesHistoryDTO();
            dto.setDate(dateStr);
            dto.setSales(sales);
            salesHistoryList.add(dto);
        });

        if (CollectionUtils.isEmpty(salesHistoryList)) {
            return generateDefaultForecast(days);
        }

        // 计算历史平均销量
        double averageSales = salesHistoryList.stream()
                .mapToInt(SalesHistoryDTO::getSales)
                .average()
                .orElse(0.0);

        // 生成预测
        List<SalesForecastDTO> forecastList = new ArrayList<>();
        Calendar forecastCalendar = Calendar.getInstance();

        for (int i = 1; i <= days; i++) {
            forecastCalendar.add(Calendar.DAY_OF_MONTH, 1);
            Date forecastDate = forecastCalendar.getTime();
            String dateStr = formatDate(forecastDate);

            // 基础预测销量
            double baseForecast = averageSales;

            // 季节因素调整
            int dayOfWeek = forecastCalendar.get(Calendar.DAY_OF_WEEK);
            if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
                // 周末销量增加20%
                baseForecast *= 1.2;
            }

            // 创建预测DTO
            SalesForecastDTO dto = new SalesForecastDTO();
            dto.setDate(dateStr);
            dto.setForecastSales((int) Math.round(baseForecast));
            dto.setConfidenceLevel(0.75); // 默认置信度75%

            forecastList.add(dto);
        }

        return forecastList;
    }

    /**
     * 生成默认预测
     * @param days 预测天数
     * @return 默认预测数据列表
     */
    private List<SalesForecastDTO> generateDefaultForecast(int days) {
        List<SalesForecastDTO> forecastList = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();

        for (int i = 1; i <= days; i++) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
            Date forecastDate = calendar.getTime();
            String dateStr = formatDate(forecastDate);

            SalesForecastDTO dto = new SalesForecastDTO();
            dto.setDate(dateStr);
            dto.setForecastSales(10); // 默认每天销量10
            dto.setConfidenceLevel(0.5); // 默认置信度50%

            forecastList.add(dto);
        }

        return forecastList;
    }

    /**
     * 格式化日期为yyyy-MM-dd
     * @param date 日期
     * @return 格式化后的日期字符串
     */
    private String formatDate(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH) + 1;
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        return String.format("%d-%02d-%02d", year, month, day);
    }

    /**
     * 计算标准差
     * @param salesHistoryList 销售历史数据
     * @param averageSales 平均销量
     * @return 标准差
     */
    private double calculateStandardDeviation(List<SalesHistoryDTO> salesHistoryList, double averageSales) {
        double sum = 0.0;
        for (SalesHistoryDTO dto : salesHistoryList) {
            sum += Math.pow(dto.getSales() - averageSales, 2);
        }
        return Math.sqrt(sum / salesHistoryList.size());
    }

    /**
     * 计算置信度
     * @param standardDeviation 标准差
     * @param averageSales 平均销量
     * @return 置信度
     */
    private double calculateConfidenceLevel(double standardDeviation, double averageSales) {
        if (averageSales == 0) {
            return 0.5;
        }

        // 变异系数（标准差/平均值），值越小，置信度越高
        double coefficientOfVariation = standardDeviation / averageSales;

        // 简单映射变异系数到置信度（0.5-0.95之间）
        return Math.max(0.5, Math.min(0.95, 1 - coefficientOfVariation));
    }

    /**
     * 计算销售趋势（简单线性回归）
     * @param salesHistoryList 销售历史数据
     * @return 趋势值（正数表示上升，负数表示下降）
     */
    private double calculateSalesTrend(List<SalesHistoryDTO> salesHistoryList) {
        if (salesHistoryList.size() < 2) {
            return 0.0;
        }

        // 按日期排序
        salesHistoryList.sort(Comparator.comparing(SalesHistoryDTO::getDate));

        // 准备数据
        int n = salesHistoryList.size();
        double[] x = new double[n];
        double[] y = new double[n];

        for (int i = 0; i < n; i++) {
            x[i] = i + 1; // 时间变量
            y[i] = salesHistoryList.get(i).getSales();
        }

        // 计算斜率（趋势）
        double sumX = Arrays.stream(x).sum();
        double sumY = Arrays.stream(y).sum();
        double sumXY = 0.0;
        double sumX2 = 0.0;

        for (int i = 0; i < n; i++) {
            sumXY += x[i] * y[i];
            sumX2 += x[i] * x[i];
        }

        double numerator = n * sumXY - sumX * sumY;
        double denominator = n * sumX2 - sumX * sumX;

        if (denominator == 0) {
            return 0.0;
        }

        return numerator / denominator;
    }
}
