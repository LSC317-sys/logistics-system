package com.example.logisticsbackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.logisticsbackend.dto.OrderCreateRequest;
import com.example.logisticsbackend.dto.OrderUpdateRequest;
import com.example.logisticsbackend.entity.Order;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 订单 Service 接口
 *
 * 面试知识点：
 * - Controller → Service → Mapper 三层架构
 * - Controller 只做参数接收和响应封装
 * - Service 处理业务逻辑
 * - Mapper 只做数据访问
 */
public interface OrderService {

    /** 分页查询订单列表（带搜索条件） */
    Page<Order> list(int pageNum, int pageSize, String orderNo, String receiverName,
                     String receiverPhone, Integer status, String priority, String region);

    /** 查询所有订单（兼容旧接口） */
    List<Order> listAll();

    /** 根据 ID 查询 */
    Order getById(Long id);

    /** 创建订单（带参数校验） */
    Order create(OrderCreateRequest request);

    /** 更新订单（兼容旧调用） */
    void update(Long id, Order order);

    /** 从 DTO 更新订单（支持部分字段） */
    void updateFromDto(Long id, OrderUpdateRequest request);

    /** 删除订单 */
    void delete(Long id);

    /** 查询待派单订单 */
    List<Order> getPendingOrders();

    /** 查询已派单（配送中）订单 */
    List<Order> getDispatchedOrders();

    /** 查询今日某状态订单数 */
    long countByStatusToday(Integer status, String today);

    /** 查询全部某状态订单数 */
    long countByStatusAll(Integer status);

    /** 总订单数 */
    long countAll();

    /** 搜索订单（按订单号关键词） */
    List<Order> search(String keyword);

    /** 按配送员ID查询订单列表 */
    List<Order> getByCourierId(Long courierId);

    /** 按配送员ID和订单状态查询 */
    List<Order> getByCourierIdAndStatus(Long courierId, Integer status);

    /**
     * 对单个订单执行地理编码（用于批量补全历史数据）
     * @return true=成功（至少解析了一个地址），false=失败
     */
    boolean geocodeOrder(Order order);

    // ========== 新增接口 ==========

    /** 获取最近10条订单 */
    List<Order> getLatestOrders();

    /** 获取今日24小时订单趋势 (hour -> count) */
    Map<Integer, Long> getTodayHourlyTrend();

    /** 计算已签收订单的平均配送时长（分钟），从 dispatchTime(updateTime近似) 到 signTime */
    double getAverageDeliveryMinutes();

    /** 按日期和状态统计订单数 */
    long countByDateAndStatus(LocalDate date, Integer status);

    /** 按日期统计所有订单数 */
    long countByDate(LocalDate date);
}
