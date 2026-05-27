package com.example.logisticsbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.logisticsbackend.entity.Feedback;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface FeedbackMapper extends BaseMapper<Feedback> {

    @Select("SELECT * FROM t_feedback WHERE submitter_id = #{submitterId} AND submitter_role = #{role} ORDER BY create_time DESC")
    List<Feedback> selectBySubmitter(@Param("submitterId") Long submitterId, @Param("role") String role);

    @Select("SELECT * FROM t_feedback ORDER BY status ASC, create_time DESC")
    List<Feedback> selectAllOrdered();

    @Update("UPDATE t_feedback SET status = 1, reply = #{reply}, update_time = NOW() WHERE id = #{id}")
    int updateReply(@Param("id") Long id, @Param("reply") String reply);
}