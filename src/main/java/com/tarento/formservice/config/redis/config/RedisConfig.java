package com.tarento.formservice.config.redis.config;

import com.tarento.formservice.utils.AppConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

@Configuration
@EnableCaching
public class RedisConfig {

    @Autowired
    AppConfiguration appConfiguration;

    @Bean
    public JedisPool jedisPool() {
        final JedisPoolConfig poolConfig = buildPoolConfig();
        return new JedisPool(poolConfig, appConfiguration.getRedisHostName(),
                Integer.parseInt(appConfiguration.getRedisPort()));
    }

    private JedisPoolConfig buildPoolConfig() {
        final JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxIdle(appConfiguration.getRedisMaxIdle());
        poolConfig.setMaxTotal(appConfiguration.getRedisMaxTotal());
        poolConfig.setMinIdle(appConfiguration.getRedisMinIdle());
        poolConfig.setTestOnBorrow(appConfiguration.getRedisTestOnBorrow());
        poolConfig.setTestOnReturn(appConfiguration.getRedisTestOnReturn());
        poolConfig.setTestWhileIdle(appConfiguration.getRedisTestWhileIdle());
        poolConfig.setMinEvictableIdleTimeMillis(appConfiguration.getRedisMinEvictableIdleTimeMillis());
        poolConfig.setTimeBetweenEvictionRunsMillis(appConfiguration.getRedisNumTestsPerEvictionRun());
        poolConfig.setNumTestsPerEvictionRun(appConfiguration.getRedisNumTestsPerEvictionRun());
        poolConfig.setBlockWhenExhausted(appConfiguration.getRedisBlockWhenExhausted());
        return poolConfig;
    }
}
