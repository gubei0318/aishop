package com.aishop.module.catalog.mapper;

import com.aishop.module.catalog.entity.BizProduct;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BizProductMapper extends BaseMapper<BizProduct> {
    @Update("UPDATE biz_product SET sales_count = sales_count + #{delta} WHERE id = #{id}")
    int incrementSales(@Param("id") Long id, @Param("delta") int delta);
}
