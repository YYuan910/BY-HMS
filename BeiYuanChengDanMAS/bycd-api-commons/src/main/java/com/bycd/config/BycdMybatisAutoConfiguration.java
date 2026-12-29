package com.bycd.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 通用配置，放在 commons，所有引了 MyBatis-Plus 的服务自动生效。
 *1. 公共字段自动填充：实体字段加填充注解后，插入/更新自动写时间
 *2. 分页插件：没有它 selectPage 不会拼 LIMIT，total 永远是 0。
 *注意：以后如果还要加多租户、乐观锁等内部拦截器，统一加在这个 Bean 里，
 * 并且分页拦截器要放在最后。
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(MetaObjectHandler.class)
public class BycdMybatisAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(MetaObjectHandler.class)
    public MetaObjectHandler bycdMetaObjectHandler() {
        return new MybatisMetaObjectHandler();
    }

    /**
     * 分页插件：把 selectPage 改写成 LIMIT 查询，并补一条 COUNT 查询
     */
    @Bean
    @ConditionalOnMissingBean(MybatisPlusInterceptor.class)
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}