
package com.example.logisticsbackend.service;

import com.example.logisticsbackend.common.BusinessException;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.entity.Courier;
import com.example.logisticsbackend.mapper.CourierMapper;
import com.example.logisticsbackend.mapper.OrderMapper;
import com.example.logisticsbackend.service.impl.DispatchServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DispatchServiceTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private CourierMapper courierMapper;

    @Mock
    private RouteService routeService;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @InjectMocks
    private DispatchServiceImpl dispatchService;

    @Test
    @DisplayName("手动派单: 正常流程")
    void dispatchOrder_Success() {
        Order order = new Order();
        order.setId(1L);
        order.setStatus(1);
        order.setCourierId(null);

        Courier courier = new Courier();
        courier.setId(2L);
        courier.setName("配送员甲");
        courier.setStatus(1);
        courier.setCurrentLoad(0);
        courier.setMaxLoad(10);

        when(orderMapper.selectById(1L)).thenReturn(order);
        when(courierMapper.selectById(2L)).thenReturn(courier);
        when(orderMapper.updateById(any(Order.class))).thenReturn(1);
        when(courierMapper.updateById(any(Courier.class))).thenReturn(1);

        var result = dispatchService.dispatchOrder(1L, 2L);

        assertEquals(200, result.getCode());
        verify(orderMapper).updateById(Mockito.<Order>argThat(o -> o.getCourierId() == 2L && o.getStatus() == 2));
    }

    @Test
    @DisplayName("手动派单: 订单已派单应抛BusinessException")
    void dispatchOrder_AlreadyAssigned_ThrowsException() {
        Order order = new Order();
        order.setId(1L);
        order.setStatus(2);
        order.setCourierId(2L);

        when(orderMapper.selectById(1L)).thenReturn(order);

        assertThrows(BusinessException.class, () -> dispatchService.dispatchOrder(1L, 3L));
    }

    @Test
    @DisplayName("手动派单: 配送员负载已满应抛BusinessException")
    void dispatchOrder_CourierFull_ThrowsException() {
        Order order = new Order();
        order.setId(1L);
        order.setStatus(1);
        order.setCourierId(null);

        Courier courier = new Courier();
        courier.setId(2L);
        courier.setName("配送员甲");
        courier.setStatus(1);
        courier.setCurrentLoad(10);
        courier.setMaxLoad(10);

        when(orderMapper.selectById(1L)).thenReturn(order);
        when(courierMapper.selectById(2L)).thenReturn(courier);

        assertThrows(BusinessException.class, () -> dispatchService.dispatchOrder(1L, 2L));
    }
}
