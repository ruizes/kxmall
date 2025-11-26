package com.kxmall.market.biz.service.goods;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.kxmall.market.data.domain.OrderSkuDO;
import com.kxmall.market.data.domain.SpuDO;
import com.kxmall.market.data.mapper.OrderSkuMapper;
import com.kxmall.market.data.mapper.SpuMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 商品销售预测业务逻辑服务
 * @author admin
 * @date 2023-10-05
 */
@Service
public class SalesPredictBizService {

    @Autowired
    private OrderSkuMapper orderSkuMapper;

    @Autowired
    private SpuMapper spuMapper;

    /**
     * 多维度商品销售预测
     * @param spuId 商品ID
     * @param predictDays 预测天数
     * @return 销量预测结果
     */
    public List<SalesPredictResult> predictSales(Long spuId, int predictDays) {
        // 1. 获取商品基本信息
        SpuDO spu = spuMapper.selectById(spuId);
        if (spu == null) {
            return Collections.emptyList();
        }

        // 2. 获取历史销售数据（最近3个月）
        Date endDate = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(endDate);
        calendar.add(Calendar.MONTH, -3);
        Date startDate = calendar.getTime();

        List<OrderSkuDO> historicalData = orderSkuMapper.selectList(new EntityWrapper<OrderSkuDO>()
                .eq("spu_id", spuId)
                .ge("gmt_create", startDate)
                .le("gmt_create", endDate));

        if (historicalData.isEmpty()) {
            return Collections.emptyList();
        }

        // 3. 按日期分组统计销量
        Map<String, Integer> dailySales = historicalData.stream()
                .collect(Collectors.groupingBy(
                        orderSku -> {
                            Calendar cal = Calendar.getInstance();
                            cal.setTime(orderSku.getGmtCreate());
                            return String.format("%d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
                        },
                        Collectors.summingInt(OrderSkuDO::getNum)
                ));

        // 4. 计算历史平均销量
        double averageSales = dailySales.values().stream().mapToInt(Integer::intValue).average().orElse(0.0);

        // 5. 考虑季节因素
        double seasonFactor = getSeasonFactor(endDate, spu.getType());

        // 6. 考虑促销活动
        double promotionFactor = getPromotionFactor(spuId, endDate, predictDays);

        // 7. 生成销量预测结果
        List<SalesPredictResult> predictResults = new ArrayList<>();
        Calendar predictCalendar = Calendar.getInstance();
        predictCalendar.setTime(endDate);

        for (int i = 1; i <= predictDays; i++) {
            predictCalendar.add(Calendar.DAY_OF_MONTH, 1);
            Date predictDate = predictCalendar.getTime();

            // 基础预测销量
            double basePredict = averageSales * seasonFactor * promotionFactor;

            // 考虑星期几的影响（这里简单示例，实际需要分析星期几的销量模式）
            double weekdayFactor = getWeekdayFactor(predictDate);
            basePredict *= weekdayFactor;

            // 四舍五入到整数
            int predictSales = (int) Math.round(basePredict);

            predictResults.add(new SalesPredictResult(predictDate, predictSales));
        }

        return predictResults;
    }

    /**
     * 获取季节因素
     * @param date 日期
     * @param spuType 商品类型
     * @return 季节因素
     */
    private double getSeasonFactor(Date date, Integer spuType) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int month = calendar.get(Calendar.MONTH) + 1;

        // 根据商品类型设置不同的季节系数
        // 假设：
        // 1-服装类：1-3月春季（1.5），4-6月夏季（2.0），7-9月秋季（1.5），10-12月冬季（2.0）
        // 2-食品类：1-3月春季（1.2），4-6月夏季（1.0），7-9月秋季（1.5），10-12月冬季（1.8）
        // 3-电子产品类：全年稳定（1.0）
        // 其他类型：默认季节系数
        if (spuType != null) {
            switch (spuType) {
                case 1: // 服装类
                    if (month >= 1 && month <= 3) {
                        return 1.5;
                    } else if (month >= 4 && month <= 6) {
                        return 2.0;
                    } else if (month >= 7 && month <= 9) {
                        return 1.5;
                    } else {
                        return 2.0;
                    }
                case 2: // 食品类
                    if (month >= 1 && month <= 3) {
                        return 1.2;
                    } else if (month >= 4 && month <= 6) {
                        return 1.0;
                    } else if (month >= 7 && month <= 9) {
                        return 1.5;
                    } else {
                        return 1.8;
                    }
                case 3: // 电子产品类
                    return 1.0;
                default:
                    break;
            }
        }

        // 默认季节系数
        if (month >= 1 && month <= 3) {
            return 1.2;
        } else if (month >= 4 && month <= 6) {
            return 1.5;
        } else if (month >= 7 && month <= 9) {
            return 1.0;
        } else {
            return 1.3;
        }
    }

    /**
     * 获取促销因素
     * @param spuId 商品ID
     * @param startDate 开始日期
     * @param predictDays 预测天数
     * @return 促销因素
     */
    private double getPromotionFactor(Long spuId, Date startDate, int predictDays) {
        // 计算预测结束日期
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(startDate);
        calendar.add(Calendar.DAY_OF_MONTH, predictDays);
        Date endDate = calendar.getTime();

        // 查询在预测期间内的所有活动
        // 这里需要根据实际的活动表结构和查询条件进行修改
        // 假设活动表中有商品ID字段，或者有活动商品关联表
        // 暂时返回默认值1.0，实际项目中需要实现具体的查询逻辑
        // 示例：查询与该商品相关的活动
        // List<ActivityDO> activities = activityMapper.selectList(new EntityWrapper<ActivityDO>()
        //         .eq("spu_id", spuId)
        //         .ge("activity_start_time", startDate)
        //         .le("activity_end_time", endDate)
        //         .eq("status", 1)); // 状态为正常的活动

        // 假设没有查询到活动，返回1.0
        // 如果查询到活动，根据活动类型设置不同的促销系数
        // 示例：
        // if (!activities.isEmpty()) {
        //     ActivityDO activity = activities.get(0);
        //     switch (activity.getActivityType()) {
        //         case 1: // 新人注册活动
        //             return 1.2;
        //         case 2: // 邀请新人活动
        //             return 1.5;
        //         case 3: // 优惠券活动
        //             return 1.8;
        //         default:
        //             return 1.0;
        //     }
        // }

        return 1.0;
    }

    /**
     * 获取星期几因素
     * @param date 日期
     * @return 星期几因素
     */
    private double getWeekdayFactor(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int weekday = calendar.get(Calendar.DAY_OF_WEEK);

        // 假设：周末（周六、周日）销量是平时的1.5倍
        if (weekday == Calendar.SATURDAY || weekday == Calendar.SUNDAY) {
            return 1.5;
        } else {
            return 1.0;
        }
    }

    /**
     * 销量预测结果
     */
    public static class SalesPredictResult {
        private Date date;
        private int sales;

        public SalesPredictResult(Date date, int sales) {
            this.date = date;
            this.sales = sales;
        }

        // getter和setter方法
        public Date getDate() {
            return date;
        }

        public void setDate(Date date) {
            this.date = date;
        }

        public int getSales() {
            return sales;
        }

        public void setSales(int sales) {
            this.sales = sales;
        }
    }
}
