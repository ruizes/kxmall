package com.kxmall.market.biz.service.rider;

import com.kxmall.market.data.domain.OrderDO;
import com.kxmall.market.data.domain.RiderDO;
import com.kxmall.market.data.domain.RiderOrderDO;
import com.kxmall.market.data.mapper.RiderOrderMapper;
import com.kxmall.market.data.enums.RiderOrderStatusType;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @description: 骑手智能派单服务
 * @author: AI Assistant
 * @date: 2023/10/05 14:45
 **/
@Service
public class RiderDispatchService {

    @Autowired
    private RiderLocationService riderLocationService;

    @Autowired
    private RiderOrderMapper riderOrderMapper;

    /**
     * 自动分配订单给最优骑手
     * @param orderDO 订单信息
     * @return 是否分配成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean autoDispatchOrder(OrderDO orderDO) {
        // 1. 获取订单的经纬度（需要从地址转换为经纬度，这里假设已经转换完成）
        double orderLon = 0.0; // 实际应用中需要通过地址解析获取
        double orderLat = 0.0; // 实际应用中需要通过地址解析获取
        
        // 2. 获取当前仓库的所有在线骑手
        List<RiderDO> onlineRiders = riderLocationService.getOnlineRidersByStorageId(orderDO.getStoreId());
        
        if (CollectionUtils.isEmpty(onlineRiders)) {
            // 没有可用骑手
            return false;
        }
        
        // 3. 筛选出在配送范围内的骑手（例如5公里内）
        final double MAX_DELIVERY_DISTANCE = 5.0; // 最大配送距离（公里）
        List<RiderDO> nearbyRiders = onlineRiders.stream()
                .filter(rider -> {
                    double distance = riderLocationService.calculateDistance(
                            rider.getLongitude(), rider.getLatitude(),
                            orderLon, orderLat);
                    return distance <= MAX_DELIVERY_DISTANCE;
                })
                .collect(Collectors.toList());
        
        if (CollectionUtils.isEmpty(nearbyRiders)) {
            // 没有在配送范围内的骑手
            return false;
        }
        
        // 4. 计算每个骑手的综合评分
        List<RiderScore> riderScores = nearbyRiders.stream()
                .map(rider -> {
                    double distance = riderLocationService.calculateDistance(
                            rider.getLongitude(), rider.getLatitude(),
                            orderLon, orderLat);
                    
                    // 计算距离评分（距离越近，评分越高）
                    double distanceScore = Math.max(0, 100 - distance * 10);
                    
                    // 计算负载评分（负载越低，评分越高）
                    int currentLoad = rider.getCurrentLoad() != null ? rider.getCurrentLoad() : 0;
                    double loadScore = Math.max(0, 100 - currentLoad * 5);
                    
                    // 计算服务评分（默认50分，如果有历史评分则使用历史评分）
                    double serviceScore = rider.getServiceScore() != null ? rider.getServiceScore() * 10 : 50;
                    
                    // 综合评分（距离占40%，负载占30%，服务评分占30%）
                    double totalScore = distanceScore * 0.4 + loadScore * 0.3 + serviceScore * 0.3;
                    
                    return new RiderScore(rider, totalScore, distance, currentLoad);
                })
                .collect(Collectors.toList());
        
        // 5. 选择综合评分最高的骑手
        RiderScore bestRiderScore = riderScores.stream()
                .max((r1, r2) -> Double.compare(r1.getTotalScore(), r2.getTotalScore()))
                .orElse(null);
        
        if (bestRiderScore == null) {
            // 没有找到合适的骑手
            return false;
        }
        
        // 6. 分配订单给选中的骑手
        return assignOrderToRider(orderDO, bestRiderScore.getRider());
    }

    /**
     * 手动分配订单给指定骑手
     * @param orderDO 订单信息
     * @param riderId 骑手ID
     * @return 是否分配成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean manualDispatchOrder(OrderDO orderDO, Long riderId) {
        // 1. 获取骑手信息
        RiderDO riderDO = new RiderDO();
        riderDO.setId(riderId);
        riderDO = riderLocationService.getRiderById(riderId);
        
        if (riderDO == null) {
            // 骑手不存在
            return false;
        }
        
        // 2. 分配订单给骑手
        return assignOrderToRider(orderDO, riderDO);
    }

    /**
     * 将订单分配给指定骑手
     * @param orderDO 订单信息
     * @param riderDO 骑手信息
     * @return 是否分配成功
     */
    private boolean assignOrderToRider(OrderDO orderDO, RiderDO riderDO) {
        // 1. 创建骑手订单
        RiderOrderDO riderOrderDO = new RiderOrderDO();
        BeanUtils.copyProperties(orderDO, riderOrderDO);
        riderOrderDO.setRiderId(riderDO.getId());
        riderOrderDO.setStatus(RiderOrderStatusType.WAITING.getCode());
        riderOrderDO.setGmtOrderCreate(new Date());
        
        // 2. 保存骑手订单
        if (riderOrderMapper.insert(riderOrderDO) <= 0) {
            return false;
        }
        
        // 3. 更新骑手的当前负载
        RiderDO updateRiderDO = new RiderDO();
        updateRiderDO.setId(riderDO.getId());
        int currentLoad = riderDO.getCurrentLoad() != null ? riderDO.getCurrentLoad() : 0;
        updateRiderDO.setCurrentLoad(currentLoad + 1);
        
        if (!riderLocationService.updateRiderLoad(updateRiderDO)) {
            // 更新负载失败，回滚订单
            throw new RuntimeException("更新骑手负载失败");
        }
        
        return true;
    }

    /**
     * 骑手接单
     * @param riderOrderId 骑手订单ID
     * @param riderId 骑手ID
     * @return 是否接单成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean takeOrder(Long riderOrderId, Long riderId) {
        // 1. 更新骑手订单状态为已接单
        RiderOrderDO updateRiderOrderDO = new RiderOrderDO();
        updateRiderOrderDO.setId(riderOrderId);
        updateRiderOrderDO.setStatus(RiderOrderStatusType.DISPENSE.getCode());
        
        if (riderOrderMapper.updateById(updateRiderOrderDO) <= 0) {
            return false;
        }
        
        return true;
    }

    /**
     * 骑手完成订单
     * @param riderOrderId 骑手订单ID
     * @param riderId 骑手ID
     * @param score 服务评分（1-5分）
     * @return 是否完成成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean completeOrder(Long riderOrderId, Long riderId, Integer score) {
        // 1. 更新骑手订单状态为已完成
        RiderOrderDO updateRiderOrderDO = new RiderOrderDO();
        updateRiderOrderDO.setId(riderOrderId);
        updateRiderOrderDO.setStatus(RiderOrderStatusType.COMPLETED.getCode());
        
        if (riderOrderMapper.updateById(updateRiderOrderDO) <= 0) {
            return false;
        }
        
        // 2. 更新骑手的当前负载（减1）
        RiderDO riderDO = riderLocationService.getRiderById(riderId);
        if (riderDO != null) {
            RiderDO updateRiderDO = new RiderDO();
            updateRiderDO.setId(riderId);
            int currentLoad = riderDO.getCurrentLoad() != null ? riderDO.getCurrentLoad() : 0;
            updateRiderDO.setCurrentLoad(Math.max(0, currentLoad - 1));
            
            riderLocationService.updateRiderLoad(updateRiderDO);
            
            // 3. 更新骑手的服务评分
            if (score != null && score >= 1 && score <= 5) {
                // 简单的评分计算逻辑：新评分 = (旧评分 * 历史订单数 + 新评分) / (历史订单数 + 1)
                // 实际应用中需要更复杂的评分算法
                double currentServiceScore = riderDO.getServiceScore() != null ? riderDO.getServiceScore() : 3.0;
                int completedOrders = riderLocationService.getCompletedOrdersCount(riderId);
                
                double newServiceScore = (currentServiceScore * completedOrders + score) / (completedOrders + 1);
                updateRiderDO.setServiceScore(Math.round(newServiceScore * 10) / 10.0);
                
                riderLocationService.updateRiderServiceScore(updateRiderDO);
            }
        }
        
        return true;
    }

    /**
     * 骑手取消订单
     * @param riderOrderId 骑手订单ID
     * @param riderId 骑手ID
     * @param reason 取消原因
     * @return 是否取消成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelOrder(Long riderOrderId, Long riderId, String reason) {
        // 1. 更新骑手订单状态为已取消
        RiderOrderDO updateRiderOrderDO = new RiderOrderDO();
        updateRiderOrderDO.setId(riderOrderId);
        updateRiderOrderDO.setStatus(RiderOrderStatusType.ABNORMAL.getCode());
        updateRiderOrderDO.setReason(reason);
        
        if (riderOrderMapper.updateById(updateRiderOrderDO) <= 0) {
            return false;
        }
        
        // 2. 更新骑手的当前负载（减1）
        RiderDO riderDO = riderLocationService.getRiderById(riderId);
        if (riderDO != null) {
            RiderDO updateRiderDO = new RiderDO();
            updateRiderDO.setId(riderId);
            int currentLoad = riderDO.getCurrentLoad() != null ? riderDO.getCurrentLoad() : 0;
            updateRiderDO.setCurrentLoad(Math.max(0, currentLoad - 1));
            
            riderLocationService.updateRiderLoad(updateRiderDO);
        }
        
        return true;
    }

    /**
     * 骑手评分内部类
     */
    private static class RiderScore {
        private RiderDO rider;
        private double totalScore;
        private double distance;
        private int currentLoad;
        
        public RiderScore(RiderDO rider, double totalScore, double distance, int currentLoad) {
            this.rider = rider;
            this.totalScore = totalScore;
            this.distance = distance;
            this.currentLoad = currentLoad;
        }
        
        // getter和setter方法
        public RiderDO getRider() {
            return rider;
        }
        
        public void setRider(RiderDO rider) {
            this.rider = rider;
        }
        
        public double getTotalScore() {
            return totalScore;
        }
        
        public void setTotalScore(double totalScore) {
            this.totalScore = totalScore;
        }
        
        public double getDistance() {
            return distance;
        }
        
        public void setDistance(double distance) {
            this.distance = distance;
        }
        
        public int getCurrentLoad() {
            return currentLoad;
        }
        
        public void setCurrentLoad(int currentLoad) {
            this.currentLoad = currentLoad;
        }
    }
}
