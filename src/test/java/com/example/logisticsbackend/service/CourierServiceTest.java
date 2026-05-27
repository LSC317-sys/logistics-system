
package com.example.logisticsbackend.service;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Courier;
import com.example.logisticsbackend.mapper.CourierMapper;
import com.example.logisticsbackend.service.impl.CourierServiceImpl;
import com.example.logisticsbackend.websocket.LogisticsWebSocketHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourierServiceTest {

    @Mock
    private CourierMapper courierMapper;

    @Mock
    private LogisticsWebSocketHandler webSocketHandler;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    @InjectMocks
    private CourierServiceImpl courierService;

    private Courier sampleCourier;

    @BeforeEach
    void setUp() {
        sampleCourier = new Courier();
        sampleCourier.setId(1L);
        sampleCourier.setName("配送员甲");
        sampleCourier.setPhone("13800138000");
        sampleCourier.setStatus(1);
        sampleCourier.setLatitude(39.9);
        sampleCourier.setLongitude(116.4);
        sampleCourier.setCurrentLoad(0);
        sampleCourier.setMaxLoad(10);
    }

    @Nested
    @DisplayName("CRUD 基本操作")
    class CrudTests {

        @Test
        @DisplayName("列表查询应返回结果")
        void listAll_ShouldReturnList() {
            when(courierMapper.selectList(any())).thenReturn(Collections.singletonList(sampleCourier));

            List<Courier> result = courierService.listAll();

            assertFalse(result.isEmpty());
        }

        @Test
        @DisplayName("根据ID查询存在配送员应返回")
        void getById_Exists_ReturnsCourier() {
            when(courierMapper.selectById(1L)).thenReturn(sampleCourier);

            Courier result = courierService.getById(1L);

            assertNotNull(result);
            assertEquals("配送员甲", result.getName());
        }

        @Test
        @DisplayName("根据ID查询不存在配送员应抛异常")
        void getById_NotExists_ThrowsException() {
            when(courierMapper.selectById(999L)).thenReturn(null);

            assertThrows(RuntimeException.class, () -> courierService.getById(999L));
        }

        @Test
        @DisplayName("创建配送员应成功")
        void create_ValidData_Success() {
            when(courierMapper.insert(any(Courier.class))).thenReturn(1);

            Courier result = courierService.create(sampleCourier);

            assertNotNull(result);
        }

        @Test
        @DisplayName("删除已存在的配送员应成功")
        void delete_Exists_Success() {
            when(courierMapper.selectById(1L)).thenReturn(sampleCourier);
            when(courierMapper.deleteById(1L)).thenReturn(1);

            assertDoesNotThrow(() -> courierService.delete(1L));
            verify(courierMapper).deleteById(1L);
        }

        @Test
        @DisplayName("更新配送员信息应成功")
        void update_ValidData_Success() {
            when(courierMapper.selectById(1L)).thenReturn(sampleCourier);
            when(courierMapper.updateById(any(Courier.class))).thenReturn(1);

            Courier update = new Courier();
            update.setName("新名字");

            assertDoesNotThrow(() -> courierService.update(1L, update));
        }

        @Test
        @DisplayName("查询空闲配送员应返回status=1的列表")
        void getFreeCouriers_ReturnsStatus1() {
            when(courierMapper.selectList(any())).thenReturn(Collections.singletonList(sampleCourier));

            List<Courier> result = courierService.getFreeCouriers();

            assertFalse(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("配送员状态更新")
    class StatusTests {

        @Test
        @DisplayName("更新状态应成功")
        void updateStatus_Valid_Success() {
            when(courierMapper.selectById(1L)).thenReturn(sampleCourier);
            when(courierMapper.updateById(any(Courier.class))).thenReturn(1);

            assertDoesNotThrow(() -> courierService.updateStatus(1L, 2));
            verify(courierMapper).updateById(Mockito.<Courier>argThat(c -> c.getStatus() == 2));
        }

        @Test
        @DisplayName("更新不存在的配送员状态应抛异常")
        void updateStatus_NotExists_ThrowsException() {
            when(courierMapper.selectById(999L)).thenReturn(null);

            assertThrows(RuntimeException.class, () -> courierService.updateStatus(999L, 2));
        }

        @Test
        @DisplayName("统计在线配送员数量")
        void countOnline_ReturnsCount() {
            when(courierMapper.selectCount(any())).thenReturn(5L);

            long count = courierService.countOnline();

            assertEquals(5L, count);
        }

        @Test
        @DisplayName("统计空闲配送员数量")
        void countFree_ReturnsCount() {
            when(courierMapper.selectCount(any())).thenReturn(3L);

            long count = courierService.countFree();

            assertEquals(3L, count);
        }
    }

    @Nested
    @DisplayName("GPS 位置上报")
    class GpsTests {

        @Test
        @DisplayName("有效GPS数据写入Redis并广播")
        void updateLocation_ValidData_Success() {
            when(stringRedisTemplate.opsForValue()).thenReturn(valueOps);

            Result<Void> result = courierService.updateLocation(1L, 39.9, 116.4);

            assertEquals(200, result.getCode());
            verify(stringRedisTemplate.opsForValue()).set(anyString(), anyString(), anyLong(), any());
            verify(webSocketHandler).broadcast(any());
        }

        @Test
        @DisplayName("空经纬度应返回错误")
        void updateLocation_NullCoords_ReturnsError() {
            Result<Void> result = courierService.updateLocation(1L, null, null);

            assertNotEquals(200, result.getCode());
        }
    }
}
