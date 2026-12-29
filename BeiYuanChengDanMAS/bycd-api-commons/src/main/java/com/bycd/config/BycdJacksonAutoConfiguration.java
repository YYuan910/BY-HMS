package com.bycd.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.time.format.DateTimeFormatter;

/**
 * 全局 Jackson 配置。
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass({ObjectMapper.class, JavaTimeModule.class})
public class BycdJacksonAutoConfiguration {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer bycdJacksonCustomizer(Environment environment) {
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(
                environment.getProperty("bycd.jackson.date-time-format", "yyyy-MM-dd HH:mm:ss"));
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(
                environment.getProperty("bycd.jackson.date-format", "yyyy-MM-dd"));
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern(
                environment.getProperty("bycd.jackson.time-format", "HH:mm:ss"));
        boolean longToString = environment.getProperty("bycd.jackson.long-to-string", Boolean.class, false);

        return builder -> {
            builder.serializers(new LocalDateTimeSerializer(dateTimeFormatter));
            builder.deserializers(new LocalDateTimeDeserializer(dateTimeFormatter));
            builder.serializers(new LocalDateSerializer(dateFormatter));
            builder.deserializers(new LocalDateDeserializer(dateFormatter));
            builder.serializers(new LocalTimeSerializer(timeFormatter));
            builder.deserializers(new LocalTimeDeserializer(timeFormatter));

            if (longToString) {
                builder.serializerByType(Long.class, ToStringSerializer.instance);
                builder.serializerByType(Long.TYPE, ToStringSerializer.instance);
            }
        };
    }
}
