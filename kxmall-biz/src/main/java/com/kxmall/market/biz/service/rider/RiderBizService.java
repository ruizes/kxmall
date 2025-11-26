package com.kxmall.market.biz.service.rider;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.kxmall.market.data.domain.RiderDO;
import com.kxmall.market.data.domain.RiderOrderDO;
import com.kxmall.market.data.enums.RiderStatusType;
import com.kxmall.market.data.enums.RiderWorkStateType;
import com.kxmall.market.data.mapper.RiderMapper;
import com.kxmall.market.data.mapper.RiderOrderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 骑手业务逻辑服务
 * @author admin
 * @date 2023-10-05
 */
@Service
public class RiderBizService {

    @Autowired
    private RiderMapper riderMapper;

    @Autowired
    private RiderOrderMapper riderOrderMapper;

    /**
     * 基于LBS的骑手智能派单
     * @param orderNo 订单编号
     * @param latitude 订单地址纬度
     * @param longitude 订单地址经度
     * @return 派单结果
     */
    public boolean assignOrder(String orderNo, Double latitude, Double longitude) {
        // 1. 获取所有可用的骑手（状态正常且正在工作）
        List<RiderDO> availableRiders = riderMapper.selectList(new EntityWrapper<RiderDO>()
                .eq("state", RiderStatusType.NOMRAL.getCode())
                .eq("work_state", RiderWorkStateType.WORKING.getCode()));

        if (availableRiders.isEmpty()) {
            return false;
        }

        // 2. 计算每个骑手与订单地址的距离
        List<RiderDistanceVO> riderDistances = availableRiders.stream()
                .map(rider -> {
                    // 这里需要从数据库或缓存中获取骑手当前位置
                    // 假设骑手位置已经存储在RiderDO中，或者需要调用定位服务
                    Double riderLat = 0.0; // 实际应该从数据库或缓存中获取
                    Double riderLng = 0.0; // 实际应该从数据库或缓存中获取
                    double distance = calculateDistance(latitude, longitude, riderLat, riderLng);
                    return new RiderDistanceVO(rider, distance);
                })
                .collect(Collectors.toList());

        // 3. 获取每个骑手当前的负载（正在配送的订单数量）
        riderDistances.forEach(riderDistance -> {
            Long riderId = riderDistance.getRider().getId();
            int orderCount = riderOrderMapper.selectCount(new EntityWrapper<RiderOrderDO>()
                    .eq("rider_id", riderId)
                    .eq("status", 1)); // 假设状态1表示正在配送
            riderDistance.setOrderCount(orderCount);
        });

        // 4. 综合距离和负载，选择最优骑手
        RiderDistanceVO bestRider = riderDistances.stream()
                .min((r1, r2) -> {
                    // 综合评分：距离权重0.6，负载权重0.4
                    double score1 = r1.getDistance() * 0.6 + r1.getOrderCount() * 0.4;
                    double score2 = r2.getDistance() * 0.6 + r2.getOrderCount() * 0.4;
                    return Double.compare(score1, score2);
                })
                .orElse(null);

        if (bestRider == null) {
            return false;
        }

        // 5. 将订单分配给最优骑手
        RiderOrderDO riderOrder = new RiderOrderDO();
        riderOrder.setOrderNo(orderNo);
        riderOrder.setRiderId(bestRider.getRider().getId());
        riderOrder.setStatus(1); // 正在配送
        // 其他订单信息需要从原始订单中获取并设置

        int result = riderOrderMapper.insert(riderOrder);
        return result > 0;
    }

    /**
     * 计算两个经纬度之间的距离（单位：公里）
     * @param lat1 纬度1
     * @param lng1 经度1
     * @param lat2 纬度2
     * @param lng2 经度2
     * @return 距离（公里）
     */
    private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        final int R = 6371; // 地球半径，单位公里
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lng2 - lng1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double distance = R * c;
        return distance;
    }

    /**
     * 骑手距离和负载VO
     */
    private static class RiderDistanceVO {
        private RiderDO rider;
        private double distance;
        private int orderCount;

        public RiderDistanceVO(RiderDO rider, double distance) {
            this.rider = rider;
            this.distance = distance;
        }

        // getter和setter方法
        public RiderDO getRider() {
            return rider;
        }

        public void setRider(RiderDO rider) {
            this.rider = rider;
        }

        public double getDistance() {
            return distance;
        }

        public void setDistance(double distance) {
            this.distance = distance;
        }

        public int getOrderCount() {
            return orderCount;
        }

        public void setOrderCount(int orderCount) {
            this.orderCount = orderCount;
        }
    }
}
