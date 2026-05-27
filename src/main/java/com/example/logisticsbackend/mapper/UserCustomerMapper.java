package com.example.logisticsbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.logisticsbackend.entity.UserCustomer;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserCustomerMapper extends BaseMapper<UserCustomer> {
}
