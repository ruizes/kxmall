package com.kxmall.market.biz.service.rider;

import com.kxmall.market.data.domain.OrderDO;
import com.kxmall.market.data.domain.RiderDO;

import java.util.List;

/**
 * 骑手智能派单服务接口
 *
 * @author kaixin
 * @version 1.0
 * @date 2020/3/10
 */
public interface RiderDispatchService {

    /**
     * 为订单分配最优骑手
     *
     * @param orderDO 订单对象
     * @return 分配的骑手信息
     */
    RiderDO dispatchOrder(OrderDO orderDO);

    /**
     * 获取可用骑手列表
     *
     * @param warehouseId 仓库ID
     * @return 可用骑手列表
     */
    List<RiderDO> getAvailableRiders(Long warehouseId);

    /**
     * 计算订单与骑手之间的距离
     *
     * @param orderDO 订单对象
     * @param riderDO 骑手对象
     * @return 距离（单位：米）
     */
    double calculateDistance(OrderDO orderDO, RiderDO riderDO);

    /**
     * 计算骑手的负载值
     *
     * @param riderId 骑手ID
     * @return 负载值
     */
    int calculateLoad(Long riderId);

    /**
     * 计算骑手的综合评分
     *
     * @param riderDO 骑手对象
     * @param distance 距离（单位：米）
     * @param load 负载值
     * @return 综合评分
     */
    double calculateScore(RiderDO riderDO, double distance, int load);
}
