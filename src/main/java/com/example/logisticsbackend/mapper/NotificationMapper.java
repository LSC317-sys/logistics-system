package com.example.logisticsbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.logisticsbackend.entity.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {

    @Select("SELECT * FROM t_notification WHERE user_id = #{userId} AND user_role = #{role} ORDER BY is_read ASC, create_time DESC LIMIT 50")
    List<Notification> selectByUser(@Param("userId") Long userId, @Param("role") String role);

    @Select("SELECT COUNT(*) FROM t_notification WHERE user_id = #{userId} AND user_role = #{role} AND is_read = 0")
    int countUnread(@Param("userId") Long userId, @Param("role") String role);

    @Update("UPDATE t_notification SET is_read = 1 WHERE id = #{id}")
    int markRead(@Param("id") Long id);

    @Update("UPDATE t_notification SET is_read = 1 WHERE user_id = #{userId} AND user_role = #{role}")
    int markAllRead(@Param("userId") Long userId, @Param("role") String role);
}