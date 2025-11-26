package com.kxmall.market.biz.service.rider;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.baomidou.mybatisplus.mapper.Wrapper;
import com.kxmall.market.core.exception.ServiceException;
import com.kxmall.market.data.domain.OrderDO;
import com.kxmall.market.data.domain.RiderDO;
import com.kxmall.market.data.domain.RiderOrderDO;
import com.kxmall.market.data.enums.RiderOrderStatusType;
import com.kxmall.market.data.mapper.RiderOrderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ObjectUtils;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 骑手订单服务实现类
 *
 * @author kaixin
 * @version 1.0
 * @date 2020/3/10
 */
@Service
public class RiderOrderServiceImpl implements RiderOrderService {

    private static final Logger logger = LoggerFactory.getLogger(RiderOrderServiceImpl.class);

    @Resource
    private RiderOrderMapper riderOrderMapper;

    /**
     * 为骑手分配订单
     *
     * @param orderDO 订单对象
     * @param riderDO 骑手对象
     * @return 骑手订单关联信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderDO assignOrderToRider(OrderDO orderDO, RiderDO riderDO) {
        if (ObjectUtils.isEmpty(orderDO)) {
            throw new ServiceException("订单对象为空");
        }

        if (ObjectUtils.isEmpty(riderDO)) {
            throw new ServiceException("骑手对象为空");
        }

        // 检查订单是否已经分配给骑手
        RiderOrderDO existingRiderOrder = getRiderOrderByOrderId(orderDO.getId());
        if (!ObjectUtils.isEmpty(existingRiderOrder)) {
            throw new ServiceException("订单已经分配给骑手");
        }

        // 创建骑手订单关联信息
        RiderOrderDO riderOrderDO = new RiderOrderDO();
        riderOrderDO.setOrderId(orderDO.getId());
        riderOrderDO.setOrderNo(orderDO.getOrderNo());
        riderOrderDO.setRiderId(riderDO.getId());
        riderOrderDO.setRiderName(riderDO.getName());
        riderOrderDO.setUserId(orderDO.getUserId());
        riderOrderDO.setUserName(orderDO.getUserName());
        riderOrderDO.setUserPhone(orderDO.getUserPhone());
        riderOrderDO.setUserAddress(orderDO.getUserAddress());
        riderOrderDO.setWarehouseId(orderDO.getWarehouseId());
        riderOrderDO.setWarehouseName(orderDO.getWarehouseName());
        riderOrderDO.setOrderAmount(orderDO.getOrderAmount());
        riderOrderDO.setPayType(orderDO.getPayType());
        riderOrderDO.setStatus(RiderOrderStatusType.WAIT_PICKUP.getCode());
        riderOrderDO.setCreateTime(new Date());
        riderOrderDO.setUpdateTime(new Date());

        // 保存骑手订单关联信息
        int result = riderOrderMapper.insert(riderOrderDO);
        if (result <= 0) {
            throw new ServiceException("分配订单失败");
        }

        logger.info("订单号：{} 已分配给骑手ID：{}", orderDO.getOrderNo(), riderDO.getId());

        return riderOrderDO;
    }

    /**
     * 更新骑手订单状态
     *
     * @param riderOrderId 骑手订单ID
     * @param status 订单状态
     * @return 更新结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateRiderOrderStatus(Long riderOrderId, Integer status) {
        if (ObjectUtils.isEmpty(riderOrderId)) {
            throw new ServiceException("骑手订单ID为空");
        }

        if (ObjectUtils.isEmpty(status)) {
            throw new ServiceException("订单状态为空");
        }

        // 检查骑手订单是否存在
        RiderOrderDO riderOrderDO = riderOrderMapper.selectById(riderOrderId);
        if (ObjectUtils.isEmpty(riderOrderDO)) {
            throw new ServiceException("骑手订单不存在");
        }

        // 更新骑手订单状态
        riderOrderDO.setStatus(status);
        riderOrderDO.setUpdateTime(new Date());

        int result = riderOrderMapper.updateById(riderOrderDO);
        return result > 0;
    }

    /**
     * 根据订单ID获取骑手订单信息
     *
     * @param orderId 订单ID
     * @return 骑手订单关联信息
     */
    @Override
    public RiderOrderDO getRiderOrderByOrderId(Long orderId) {
        if (ObjectUtils.isEmpty(orderId)) {
            throw new ServiceException("订单ID为空");
        }

        Wrapper<RiderOrderDO> wrapper = new EntityWrapper<>();
        wrapper.eq("order_id", orderId);

        return riderOrderMapper.selectOne(wrapper);
    }

    /**
     * 根据骑手ID获取骑手当前订单列表
     *
     * @param riderId 骑手ID
     * @return 骑手当前订单列表
     */
    @Override
    public List<RiderOrderDO> getCurrentOrdersByRiderId(Long riderId) {
        if (ObjectUtils.isEmpty(riderId)) {
            throw new ServiceException("骑手ID为空");
        }

        Wrapper<RiderOrderDO> wrapper = new EntityWrapper<>();
        wrapper.eq("rider_id", riderId)
                .in("status", 1, 2); // 待取货和配送中状态的订单

        return riderOrderMapper.selectList(wrapper);
    }
}
