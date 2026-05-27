package com.example.logisticsbackend.common;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.concurrent.TimeUnit;

/**
 * 幂等性工具类
 *
 * 基于请求头中的 Idempotent-Token（幂等键）
 * 使用 Redis SET NX EX 实现防重放
 *
 * 面试知识点：
 * - SET NX + TTL 实现分布式锁级别幂等
 * - 同一幂等键在 TTL 内重复请求返回已有结果，防止重复提交
 * - 前端应在关键操作（创建订单、派单、签收）前生成唯一幂等键
 */
@Component
public class IdempotentUtil {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String IDEMPOTENT_PREFIX = "idempotent:";
    private static final long DEFAULT_TTL_SECONDS = 600; // 10分钟

    /**
     * 检查并注册幂等键
     * @param idempotentKey 幂等键（通常从请求头 Idempotent-Token 获取）
     * @return true=首次请求（可以继续处理） false=重复请求（应拦截）
     */
    public boolean checkAndSet(String idempotentKey) {
        if (!StringUtils.hasText(idempotentKey)) {
            // 未传幂等键，默认放行（兼容旧请求）
            return true;
        }
        String key = IDEMPOTENT_PREFIX + idempotentKey;
        Boolean success = redisTemplate.opsForValue()
                .setIfAbsent(key, "1", DEFAULT_TTL_SECONDS, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(success);
    }

    /**
     * 手动释放幂等键（异常回滚时调用）
     */
    public void release(String idempotentKey) {
        if (StringUtils.hasText(idempotentKey)) {
            redisTemplate.delete(IDEMPOTENT_PREFIX + idempotentKey);
        }
    }
}
