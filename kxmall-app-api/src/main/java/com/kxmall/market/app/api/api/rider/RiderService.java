package com.kxmall.market.app.api.api.rider;

import com.kxmall.market.core.annotation.HttpMethod;
import com.kxmall.market.core.annotation.HttpOpenApi;
import com.kxmall.market.core.annotation.HttpParam;
import com.kxmall.market.core.annotation.HttpParamType;
import com.kxmall.market.core.annotation.param.NotNull;
import com.kxmall.market.core.exception.ServiceException;

/**
 * 骑手服务API接口
 * @author admin
 * @date 2023-10-05
 */
@HttpOpenApi(group = "rider", description = "骑手服务")
public interface RiderService {

    @HttpMethod(description = "智能派单")
    public Boolean assignOrder(
            @NotNull @HttpParam(name = "orderNo", type = HttpParamType.COMMON, description = "订单编号") String orderNo,
            @NotNull @HttpParam(name = "latitude", type = HttpParamType.COMMON, description = "订单地址纬度") Double latitude,
            @NotNull @HttpParam(name = "longitude", type = HttpParamType.COMMON, description = "订单地址经度") Double longitude
            ) throws ServiceException;

}