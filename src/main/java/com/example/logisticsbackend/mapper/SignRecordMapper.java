package com.example.logisticsbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.logisticsbackend.entity.SignRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SignRecordMapper extends BaseMapper<SignRecord> {
}
