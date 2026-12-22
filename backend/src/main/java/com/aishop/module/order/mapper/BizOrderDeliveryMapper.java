package com.aishop.module.order.mapper;

import com.aishop.module.order.entity.BizOrderDelivery;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BizOrderDeliveryMapper extends BaseMapper<BizOrderDelivery> {
    @Update("UPDATE biz_order_delivery SET view_count = view_count + 1, last_view_time = CURRENT_TIMESTAMP WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);
}
