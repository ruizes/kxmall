package com.kxmall.market.biz.service.rider;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.kxmall.market.data.domain.RiderDO;
import com.kxmall.market.data.mapper.RiderMapper;
import com.kxmall.market.data.enums.RiderStatusType;
import com.kxmall.market.data.enums.RiderWorkStateType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * @description: 骑手位置服务
 * @author: AI Assistant
 * @date: 2023/10/05 14:30
 **/
@Service
public class RiderLocationService {

    @Autowired
    private RiderMapper riderMapper;

    /**
     * 更新骑手位置
     * @param riderId 骑手ID
     * @param longitude 经度
     * @param latitude 纬度
     * @return 是否更新成功
     */
    public boolean updateRiderLocation(Long riderId, Double longitude, Double latitude) {
        RiderDO riderDO = new RiderDO();
        riderDO.setId(riderId);
        riderDO.setLongitude(longitude);
        riderDO.setLatitude(latitude);
        
        return riderMapper.updateById(riderDO) > 0;
    }

    /**
     * 获取所有在线骑手
     * @return 在线骑手列表
     */
    public List<RiderDO> getAllOnlineRiders() {
        return riderMapper.selectList(new EntityWrapper<RiderDO>()
                .eq("state", RiderStatusType.NOMRAL.getCode())
                .eq("work_state", RiderWorkStateType.WORKING.getCode())
                .isNotNull("longitude")
                .isNotNull("latitude"));
    }

    /**
     * 根据仓库ID获取在线骑手
     * @param storageId 仓库ID
     * @return 在线骑手列表
     */
    public List<RiderDO> getOnlineRidersByStorageId(Long storageId) {
        if (storageId == null) {
            return getAllOnlineRiders();
        }
        
        return riderMapper.selectList(new EntityWrapper<RiderDO>()
                .eq("storage_id", storageId)
                .eq("state", RiderStatusType.NOMRAL.getCode())
                .eq("work_state", RiderWorkStateType.WORKING.getCode())
                .isNotNull("longitude")
                .isNotNull("latitude"));
    }

    /**
     * 计算两个坐标之间的距离（公里）
     * @param lon1 第一个点的经度
     * @param lat1 第一个点的纬度
     * @param lon2 第二个点的经度
     * @param lat2 第二个点的纬度
     * @return 距离（公里）
     */
    public double calculateDistance(double lon1, double lat1, double lon2, double lat2) {
        // 地球半径（公里）
        final double EARTH_RADIUS = 6371.0;
        
        // 将角度转换为弧度
        double radLat1 = Math.toRadians(lat1);
        double radLat2 = Math.toRadians(lat2);
        double radLon1 = Math.toRadians(lon1);
        double radLon2 = Math.toRadians(lon2);
        
        // 计算纬度差
        double deltaLat = radLat2 - radLat1;
        // 计算经度差
        double deltaLon = radLon2 - radLon1;
        
        // 使用Haversine公式计算距离
        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2) +
                Math.cos(radLat1) * Math.cos(radLat2) *
                Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        
        // 计算距离
        double distance = EARTH_RADIUS * c;
        
        // 保留两位小数
        return Math.round(distance * 100) / 100.0;
    }
    
    /**
     * 根据骑手ID获取骑手信息
     * @param riderId 骑手ID
     * @return 骑手信息
     */
    public RiderDO getRiderById(Long riderId) {
        if (riderId == null) {
            return null;
        }
        return riderMapper.selectById(riderId);
    }
    
    /**
     * 更新骑手负载
     * @param riderDO 骑手信息
     * @return 是否更新成功
     */
    public boolean updateRiderLoad(RiderDO riderDO) {
        if (riderDO == null || riderDO.getId() == null) {
            return false;
        }
        return riderMapper.updateById(riderDO) > 0;
    }
    
    /**
     * 获取骑手完成订单数
     * @param riderId 骑手ID
     * @return 完成订单数
     */
    public int getCompletedOrdersCount(Long riderId) {
        if (riderId == null) {
            return 0;
        }
        // 实际应用中需要从骑手订单表中统计完成的订单数
        // 这里先返回一个默认值
        return 10;
    }
    
    /**
     * 更新骑手服务评分
     * @param riderDO 骑手信息
     * @return 是否更新成功
     */
    public boolean updateRiderServiceScore(RiderDO riderDO) {
        if (riderDO == null || riderDO.getId() == null) {
            return false;
        }
        return riderMapper.updateById(riderDO) > 0;
    }
}
