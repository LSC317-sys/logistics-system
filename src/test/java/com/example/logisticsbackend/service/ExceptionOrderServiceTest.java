
package com.example.logisticsbackend.service;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.ExceptionOrder;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.mapper.ExceptionOrderMapper;
import com.example.logisticsbackend.mapper.OrderMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * ExceptionOrderService 单元测试
 *
 * ExceptionOrderService 没有接口，直接在类上 @Service，
 * 用 @InjectMocks 直接测试实现类
 */
@ExtendWith(MockitoExtension.class)
class ExceptionOrderServiceTest {

    @Mock
    private ExceptionOrderMapper exceptionOrderMapper;

    @Mock
    private OrderMapper orderMapper;

    @InjectMocks
    private ExceptionOrderService exceptionOrderService;

    @Nested
    @DisplayName("提交异常")
    class SubmitTests {

        @Test
        @DisplayName("提交有效异常应成功并将订单状态置为4")
        void submit_ValidData_Success() {
            ExceptionOrder eo = new ExceptionOrder();
            eo.setOrderId(1L);
            eo.setExceptionType(1); // 1=配送超时
            eo.setDescription("客户长时间未接听电话");

            Order order = new Order();
            order.setId(1L);
            order.setStatus(2);

            when(exceptionOrderMapper.insert(any(ExceptionOrder.class))).thenReturn(1);
            when(orderMapper.selectById(1L)).thenReturn(order);
            when(orderMapper.updateById(any(Order.class))).thenReturn(1);

            Result<ExceptionOrder> result = exceptionOrderService.submit(eo);

            assertEquals(200, result.getCode());
            assertNotNull(result.getData());
            assertEquals(0, result.getData().getHandleStatus()); // 未处理

            // 验证订单状态已更新为异常
            verify(orderMapper).updateById(Mockito.<Order>argThat(o -> o.getStatus() == 4));
        }

        @Test
        @DisplayName("提交异常时订单ID为空应报错")
        void submit_NullOrderId_ReturnsError() {
            ExceptionOrder eo = new ExceptionOrder();

            Result<ExceptionOrder> result = exceptionOrderService.submit(eo);

            assertNotEquals(200, result.getCode());
            verify(exceptionOrderMapper, never()).insert(any(ExceptionOrder.class));
        }
    }

    @Nested
    @DisplayName("查询异常列表")
    class ListTests {

        @Test
        @DisplayName("查询异常列表应返回结果")
        void list_ShouldReturnList() {
            ExceptionOrder eo = new ExceptionOrder();
            eo.setId(1L);
            eo.setOrderId(1L);
            when(exceptionOrderMapper.selectList(any())).thenReturn(Collections.singletonList(eo));

            Result<List<ExceptionOrder>> result = exceptionOrderService.list();

            assertEquals(200, result.getCode());
            assertFalse(result.getData().isEmpty());
        }
    }

    @Nested
    @DisplayName("处理异常")
    class HandleTests {

        @Test
        @DisplayName("处理异常应更新handleStatus为2并将订单状态恢复为2")
        void handle_ValidData_Success() {
            ExceptionOrder eo = new ExceptionOrder();
            eo.setId(1L);
            eo.setOrderId(1L);
            eo.setHandleStatus(0);

            Order order = new Order();
            order.setId(1L);
            order.setStatus(4);

            when(exceptionOrderMapper.selectById(1L)).thenReturn(eo);
            when(exceptionOrderMapper.updateById(any(ExceptionOrder.class))).thenReturn(1);
            when(orderMapper.selectById(1L)).thenReturn(order);
            when(orderMapper.updateById(any(Order.class))).thenReturn(1);

            Result<ExceptionOrder> result = exceptionOrderService.handle(1L, "已重新派单");

            assertEquals(200, result.getCode());
            assertEquals(2, result.getData().getHandleStatus());
            assertEquals("已重新派单", result.getData().getHandleResult());

            verify(orderMapper).updateById(Mockito.<Order>argThat(o -> o.getStatus() == 2));
        }

        @Test
        @DisplayName("处理不存在的异常应报错")
        void handle_NotFound_ReturnsError() {
            when(exceptionOrderMapper.selectById(999L)).thenReturn(null);

            Result<ExceptionOrder> result = exceptionOrderService.handle(999L, "忽略");

            assertNotEquals(200, result.getCode());
        }
    }
}
