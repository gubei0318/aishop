package com.aishop.module.order.mapper;

import com.aishop.module.order.entity.BizOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface BizOrderMapper extends BaseMapper<BizOrder> {
    @Update("UPDATE biz_order SET status = 'PAID', transaction_id = #{txId}, pay_time = #{payTime}, update_time = CURRENT_TIMESTAMP WHERE order_no = #{orderNo} AND status = 'PENDING_PAY'")
    int casMarkPaid(@Param("orderNo") String orderNo, @Param("txId") String txId, @Param("payTime") LocalDateTime payTime);

    @Update("UPDATE biz_order SET status = 'EXPIRED', update_time = CURRENT_TIMESTAMP WHERE id = #{id} AND status = 'PENDING_PAY'")
    int casMarkExpired(@Param("id") Long id);
}
