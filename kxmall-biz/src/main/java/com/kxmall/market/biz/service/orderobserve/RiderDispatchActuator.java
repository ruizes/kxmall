package com.kxmall.market.biz.service.orderobserve;

import com.kxmall.market.biz.service.rider.RiderDispatchService;
import com.kxmall.market.core.exception.ServiceException;
import com.kxmall.market.data.domain.OrderDO;
import com.kxmall.market.data.enums.OrderStatusType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import javax.annotation.Resource;

/**
 * 骑手智能派单执行器
 *
 * @author kaixin
 * @version 1.0
 * @date 2020/3/10
 */
@Component
public class RiderDispatchActuator implements OrderObserver {

    private static final Logger logger = LoggerFactory.getLogger(RiderDispatchActuator.class);

    @Resource
    private RiderDispatchService riderDispatchService;

    /**
     * 处理订单派单
     *
     * @param obj 默认传参对象
     */
    @Override
    public void doSomeThing(OrderUpdater obj) {
        if (ObjectUtils.isEmpty(obj.getOrderDo())) {
            logger.warn("订单对象为空，无法进行派单");
            return;
        }

        OrderDO orderDO = obj.getOrderDo();
        logger.info("开始处理订单派单，订单号：{}", orderDO.getOrderNo());

        try {
            // 只有待出库状态的订单才需要派单
            if (orderDO.getStatus() == OrderStatusType.WAIT_STOCK.getCode()) {
                riderDispatchService.dispatchOrder(orderDO);
                logger.info("订单派单完成，订单号：{}", orderDO.getOrderNo());
            } else {
                logger.info("订单状态不是待出库，不需要派单，订单号：{}", orderDO.getOrderNo());
            }
        } catch (ServiceException e) {
            logger.error("订单派单失败，订单号：{}", orderDO.getOrderNo(), e);
        }
    }
}
