package com.kxmall.market.app.api.api.rider;

import com.kxmall.market.biz.service.rider.RiderBizService;
import com.kxmall.market.core.exception.ServiceException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 骑手服务API实现类
 * @author admin
 * @date 2023-10-05
 */
@Service
public class RiderServiceImpl implements RiderService {

    @Resource
    private RiderBizService riderBizService;

    @Override
    public Boolean assignOrder(String orderNo, Double latitude, Double longitude) throws ServiceException {
        return riderBizService.assignOrder(orderNo, latitude, longitude);
    }

}