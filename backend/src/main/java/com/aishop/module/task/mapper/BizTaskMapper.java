package com.aishop.module.task.mapper;

import com.aishop.module.task.entity.BizTask;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BizTaskMapper extends BaseMapper<BizTask> {
    @Update("UPDATE biz_task SET approved_count = approved_count + 1 WHERE id = #{id} AND (quota = 0 OR approved_count < quota)")
    int tryIncrementApproved(@Param("id") Long id);
}
