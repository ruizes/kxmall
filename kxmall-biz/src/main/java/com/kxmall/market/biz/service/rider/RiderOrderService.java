package com.kxmall.market.biz.service.rider;

import com.kxmall.market.data.domain.OrderDO;
import com.kxmall.market.data.domain.RiderDO;
import com.kxmall.market.data.domain.RiderOrderDO;

/**
 * 骑手订单服务接口
 *
 * @author kaixin
 * @version 1.0
 * @date 2020/3/10
 */
public interface RiderOrderService {

    /**
     * 为骑手分配订单
     *
     * @param orderDO 订单对象
     * @param riderDO 骑手对象
     * @return 骑手订单关联信息
     */
    RiderOrderDO assignOrderToRider(OrderDO orderDO, RiderDO riderDO);

    /**
     * 更新骑手订单状态
     *
     * @param riderOrderId 骑手订单ID
     * @param status 订单状态
     * @return 更新结果
     */
    boolean updateRiderOrderStatus(Long riderOrderId, Integer status);

    /**
     * 根据订单ID获取骑手订单信息
     *
     * @param orderId 订单ID
     * @return 骑手订单关联信息
     */
    RiderOrderDO getRiderOrderByOrderId(Long orderId);

    /**
     * 根据骑手ID获取骑手当前订单列表
     *
     * @param riderId 骑手ID
     * @return 骑手当前订单列表
     */
    java.util.List<RiderOrderDO> getCurrentOrdersByRiderId(Long riderId);
}
