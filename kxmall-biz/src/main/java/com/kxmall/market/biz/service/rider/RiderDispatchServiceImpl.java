package com.kxmall.market.biz.service.rider;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.baomidou.mybatisplus.mapper.Wrapper;
import com.kxmall.market.core.exception.ServiceException;
import com.kxmall.market.data.domain.OrderDO;
import com.kxmall.market.data.domain.RiderDO;
import com.kxmall.market.data.domain.RiderOrderDO;
import com.kxmall.market.data.enums.RiderStatusType;
import com.kxmall.market.data.enums.RiderWorkStateType;
import com.kxmall.market.data.mapper.RiderMapper;
import com.kxmall.market.data.mapper.RiderOrderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

import javax.annotation.Resource;
import java.util.List;
import java.util.Optional;

/**
 * 骑手智能派单服务实现类
 *
 * @author kaixin
 * @version 1.0
 * @date 2020/3/10
 */
@Service
public class RiderDispatchServiceImpl implements RiderDispatchService {

    private static final Logger logger = LoggerFactory.getLogger(RiderDispatchServiceImpl.class);

    @Resource
    private RiderMapper riderMapper;

    @Resource
    private RiderOrderMapper riderOrderMapper;

    @Resource
    private RiderOrderService riderOrderService;

    /**
     * 距离权重系数
     */
    private static final double DISTANCE_WEIGHT = 0.4;

    /**
     * 负载权重系数
     */
    private static final double LOAD_WEIGHT = 0.3;

    /**
     * 评分权重系数
     */
    private static final double SCORE_WEIGHT = 0.3;

    /**
     * 最大配送距离（单位：米）
     */
    private static final double MAX_DELIVERY_DISTANCE = 5000.0;

    /**
     * 为订单分配最优骑手
     *
     * @param orderDO 订单对象
     * @return 分配的骑手信息
     */
    @Override
    public RiderDO dispatchOrder(OrderDO orderDO) {
        if (ObjectUtils.isEmpty(orderDO)) {
            throw new ServiceException("订单对象为空");
        }

        if (ObjectUtils.isEmpty(orderDO.getWarehouseId())) {
            throw new ServiceException("订单仓库ID为空");
        }

        // 获取可用骑手列表
        List<RiderDO> availableRiders = getAvailableRiders(orderDO.getWarehouseId());
        if (ObjectUtils.isEmpty(availableRiders)) {
            throw new ServiceException("当前仓库没有可用骑手");
        }

        // 计算每个骑手的综合评分
        RiderDO bestRider = null;
        double bestScore = Double.MIN_VALUE;

        for (RiderDO rider : availableRiders) {
            double distance = calculateDistance(orderDO, rider);
            int load = calculateLoad(rider.getId());
            double score = calculateScore(rider, distance, load);

            logger.info("骑手ID：{}，距离：{}米，负载：{}，综合评分：{}", rider.getId(), distance, load, score);

            if (score > bestScore) {
                bestScore = score;
                bestRider = rider;
            }
        }

        if (ObjectUtils.isEmpty(bestRider)) {
            throw new ServiceException("未找到合适的骑手");
        }

        // 为骑手分配订单
        riderOrderService.assignOrderToRider(orderDO, bestRider);

        logger.info("订单号：{} 已分配给骑手ID：{}", orderDO.getOrderNo(), bestRider.getId());

        return bestRider;
    }

    /**
     * 获取可用骑手列表
     *
     * @param warehouseId 仓库ID
     * @return 可用骑手列表
     */
    @Override
    public List<RiderDO> getAvailableRiders(Long warehouseId) {
        Wrapper<RiderDO> wrapper = new EntityWrapper<>();
        wrapper.eq("warehouse_id", warehouseId)
                .eq("status", RiderStatusType.NORMAL.getCode())
                .eq("work_state", RiderWorkStateType.ONLINE.getCode());

        return riderMapper.selectList(wrapper);
    }

    /**
     * 计算订单与骑手之间的距离
     *
     * @param orderDO 订单对象
     * @param riderDO 骑手对象
     * @return 距离（单位：米）
     */
    @Override
    public double calculateDistance(OrderDO orderDO, RiderDO riderDO) {
        // 这里需要实现真实的LBS距离计算，暂时返回一个模拟值
        // 实际应用中应该使用百度地图API、高德地图API等计算两点之间的距离
        // 例如：使用Haversine公式计算经纬度之间的距离
        return Math.random() * 5000.0;
    }

    /**
     * 计算骑手的负载值
     *
     * @param riderId 骑手ID
     * @return 负载值
     */
    @Override
    public int calculateLoad(Long riderId) {
        Wrapper<RiderOrderDO> wrapper = new EntityWrapper<>();
        wrapper.eq("rider_id", riderId)
                .in("status", 1, 2); // 待取货和配送中状态的订单

        return riderOrderMapper.selectCount(wrapper);
    }

    /**
     * 计算骑手的综合评分
     *
     * @param riderDO 骑手对象
     * @param distance 距离（单位：米）
     * @param load 负载值
     * @return 综合评分
     */
    @Override
    public double calculateScore(RiderDO riderDO, double distance, int load) {
        // 距离评分：距离越近评分越高，超过最大距离评分0
        double distanceScore = distance <= MAX_DELIVERY_DISTANCE ? (1 - distance / MAX_DELIVERY_DISTANCE) : 0.0;

        // 负载评分：负载越小评分越高，假设最大负载为5单
        int maxLoad = 5;
        double loadScore = load <= maxLoad ? (1 - (double) load / maxLoad) : 0.0;

        // 骑手评分：骑手自身的评分，范围0-5
        double riderScore = Optional.ofNullable(riderDO.getScore()).orElse(3.0) / 5.0;

        // 综合评分：加权平均
        double totalScore = distanceScore * DISTANCE_WEIGHT + loadScore * LOAD_WEIGHT + riderScore * SCORE_WEIGHT;

        return totalScore;
    }
}
