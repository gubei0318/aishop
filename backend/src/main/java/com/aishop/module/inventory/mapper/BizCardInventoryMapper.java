package com.aishop.module.inventory.mapper;

import com.aishop.module.inventory.entity.BizCardInventory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface BizCardInventoryMapper extends BaseMapper<BizCardInventory> {

    List<BizCardInventory> lockAvailableCards(@Param("skuId") Long skuId, @Param("limit") int limit);

    @Select("SELECT COUNT(1) FROM biz_card_inventory WHERE sku_id = #{skuId} AND status = 'AVAILABLE' AND deleted = 0")
    int countAvailableBySku(@Param("skuId") Long skuId);

    @Update("UPDATE biz_card_inventory SET status = 'AVAILABLE', locked_order_id = NULL, locked_until = NULL, update_time = CURRENT_TIMESTAMP WHERE locked_order_id = #{orderId} AND status = 'LOCKED'")
    int releaseByOrderId(@Param("orderId") Long orderId);

    @Update("UPDATE biz_card_inventory SET status = 'SOLD', sold_order_id = #{orderId}, sold_time = #{soldTime}, locked_order_id = NULL, locked_until = NULL, update_time = CURRENT_TIMESTAMP WHERE id = #{cardId}")
    int markSold(@Param("cardId") Long cardId, @Param("orderId") Long orderId, @Param("soldTime") LocalDateTime soldTime);

    @Update("UPDATE biz_card_inventory SET status = 'LOCKED', locked_order_id = #{orderId}, locked_until = #{lockedUntil}, update_time = CURRENT_TIMESTAMP WHERE id = #{cardId} AND status = 'AVAILABLE'")
    int lockCard(@Param("cardId") Long cardId, @Param("orderId") Long orderId, @Param("lockedUntil") LocalDateTime lockedUntil);
}
