
package com.example.logisticsbackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.logisticsbackend.dto.OrderCreateRequest;
import com.example.logisticsbackend.dto.OrderUpdateRequest;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.mapper.OrderMapper;
import com.example.logisticsbackend.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private GeocodingService geocodingService;

    @InjectMocks
    private OrderServiceImpl orderService;

    private Order sampleOrder;

    @BeforeEach
    void setUp() {
        sampleOrder = new Order();
        sampleOrder.setId(1L);
        sampleOrder.setOrderNo("ORD123456789");
        sampleOrder.setSenderName("张三");
        sampleOrder.setSenderPhone("13800138000");
        sampleOrder.setSenderAddress("北京市海淀区");
        sampleOrder.setReceiverName("李四");
        sampleOrder.setReceiverPhone("13900139000");
        sampleOrder.setReceiverAddress("上海市浦东新区");
        sampleOrder.setGoodsName("文件");
        sampleOrder.setStatus(1);
        sampleOrder.setPriority(0);
        sampleOrder.setCreateTime(LocalDateTime.now());
    }

    @Nested
    @DisplayName("创建订单")
    class CreateOrderTests {

        @Test
        @DisplayName("正常创建订单应返回完整订单对象")
        void createOrder_ValidRequest_ReturnsOrder() {
            OrderCreateRequest req = new OrderCreateRequest();
            req.setSenderName("张三");
            req.setSenderPhone("13800138000");
            req.setSenderAddress("北京市海淀区");
            req.setReceiverName("李四");
            req.setReceiverPhone("13900139000");
            req.setReceiverAddress("上海市浦东新区");
            req.setGoodsName("文件");

            when(orderMapper.insert(any(Order.class))).thenReturn(1);

            Order result = orderService.create(req);

            assertNotNull(result);
            assertEquals("张三", result.getSenderName());
            assertEquals(1, result.getStatus());
            assertNotNull(result.getOrderNo());
            assertTrue(result.getOrderNo().startsWith("ORD"));

            verify(orderMapper, times(1)).insert(any(Order.class));
        }

        @Test
        @DisplayName("订单号应基于时间戳生成")
        void createOrder_OrderNoIsTimestampBased() {
            OrderCreateRequest req = new OrderCreateRequest();
            req.setSenderName("张三");
            req.setSenderPhone("13800138000");
            req.setSenderAddress("地址");
            req.setReceiverName("李四");
            req.setReceiverPhone("13900139000");
            req.setReceiverAddress("地址");

            when(orderMapper.insert(any(Order.class))).thenReturn(1);

            Order result = orderService.create(req);

            assertTrue(result.getOrderNo().startsWith("ORD"));
            assertTrue(result.getOrderNo().length() > 10);
        }
    }

    @Nested
    @DisplayName("查询订单")
    class GetOrderTests {

        @Test
        @DisplayName("根据ID查询存在订单应返回订单")
        void getById_OrderExists_ReturnsOrder() {
            when(orderMapper.selectById(1L)).thenReturn(sampleOrder);

            Order result = orderService.getById(1L);

            assertNotNull(result);
            assertEquals("ORD123456789", result.getOrderNo());
        }

        @Test
        @DisplayName("根据ID查询不存在订单应抛异常")
        void getById_OrderNotExists_ThrowsException() {
            when(orderMapper.selectById(999L)).thenReturn(null);

            assertThrows(RuntimeException.class, () -> orderService.getById(999L));
        }

        @Test
        @DisplayName("分页查询应返回分页对象")
        void list_WithPaging_ReturnsPage() {
            Page<Order> mockPage = new Page<>(1, 10);
            mockPage.setRecords(Collections.singletonList(sampleOrder));
            mockPage.setTotal(1);
            when(orderMapper.selectPage(any(Page.class), any())).thenReturn(mockPage);

            Page<Order> result = orderService.list(1, 10, null, null, null, null, null, null);

            assertNotNull(result);
            assertEquals(1, result.getTotal());
            assertEquals(1, result.getRecords().size());
        }

        @Test
        @DisplayName("待派单查询应只返回status=1的订单")
        void getPendingOrders_ReturnsStatus1Orders() {
            when(orderMapper.selectUnassignedOrders()).thenReturn(Collections.singletonList(sampleOrder));

            List<Order> result = orderService.getPendingOrders();

            assertFalse(result.isEmpty());
            assertEquals(1, result.get(0).getStatus());
        }
    }

    @Nested
    @DisplayName("更新订单")
    class UpdateOrderTests {

        @Test
        @DisplayName("合法状态跳转应成功")
        void updateFromDto_ValidStatusTransition_Success() {
            Order existing = new Order();
            existing.setId(1L);
            existing.setStatus(1);

            OrderUpdateRequest req = new OrderUpdateRequest();
            req.setStatus(2);

            when(orderMapper.selectById(1L)).thenReturn(existing);
            when(orderMapper.updateById(any(Order.class))).thenReturn(1);

            assertDoesNotThrow(() -> orderService.updateFromDto(1L, req));
        }

        @Test
        @DisplayName("跳过中间状态（0→2）应抛异常")
        void updateFromDto_InvalidStatusTransition_ThrowsException() {
            Order existing = new Order();
            existing.setId(1L);
            existing.setStatus(0);

            OrderUpdateRequest req = new OrderUpdateRequest();
            req.setStatus(2);

            when(orderMapper.selectById(1L)).thenReturn(existing);

            assertThrows(RuntimeException.class, () -> orderService.updateFromDto(1L, req));
        }
    }

    @Nested
    @DisplayName("删除订单")
    class DeleteOrderTests {

        @Test
        @DisplayName("删除已存在的订单应成功")
        void delete_OrderExists_Success() {
            // delete() internall calls getById() which calls selectById
            when(orderMapper.selectById(1L)).thenReturn(sampleOrder);
            when(orderMapper.deleteById(1L)).thenReturn(1);

            assertDoesNotThrow(() -> orderService.delete(1L));
            verify(orderMapper, times(1)).deleteById(1L);
        }
    }

    @Nested
    @DisplayName("订单搜索")
    class SearchOrderTests {

        @Test
        @DisplayName("按订单号搜索应返回匹配结果")
        void search_ByOrderNo_ReturnsMatchingOrders() {
            when(orderMapper.selectList(any())).thenReturn(Collections.singletonList(sampleOrder));

            List<Order> result = orderService.search("ORD123");

            assertFalse(result.isEmpty());
        }
    }
}
