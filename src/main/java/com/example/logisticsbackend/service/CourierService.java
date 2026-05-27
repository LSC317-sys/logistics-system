package com.example.logisticsbackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Courier;

import java.util.List;

public interface CourierService {

    Result<Void> updateLocation(Long id, Double lat, Double lon);

    /** 分页查询配送员列表（带搜索条件） */
    Page<Courier> list(int pageNum, int pageSize, String keyword, Integer status);

    /** 通过 userId 查找配送员 */
    Courier getByUserId(Long userId);

    /** 查询所有配送员 */
    List<Courier> listAll();

    /** 根据 ID 查询 */
    Courier getById(Long id);

    /** 创建配送员 */
    Courier create(Courier courier);

    /** 更新配送员 */
    void update(Long id, Courier courier);

    /** 删除配送员 */
    void delete(Long id);

    /** 查询空闲配送员 */
    List<Courier> getFreeCouriers();

    /** 更新配送员状态（1=空闲/空闲 2=配送中 3=离线） */
    void updateStatus(Long id, Integer status);

    /** 统计在线配送员数量（status=1空闲 或 2配送中） */
    long countOnline();

    /** 统计空闲配送员数量（status=1） */
    long countFree();
}
