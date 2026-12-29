package com.bycd.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

/**
 * 网关启动预热。
 *
 * <p>首次请求慢的根因是 Nacos 实例缓存 + 目标服务连接池懒加载，
 * 启动后主动把每个实例打一遍，真实用户的第一笔请求就不会再等十几秒。</p>
 *
 * @author Yuan
 * @date 2026/11/21
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GatewayWarmUp implements ApplicationRunner {

    private final DiscoveryClient discoveryClient;
    private final WebClient.Builder webClientBuilder;

    @Override
    public void run(ApplicationArguments args) {
        // 启动时先打一轮（此时实例可能还没全部注册）
        warmAll();
        // 15 秒后再补一轮，确保 Nacos 实例已同步、服务连接池已建立
        Mono.delay(Duration.ofSeconds(15))
                .then(Mono.fromRunnable(this::warmAll))
                .onErrorResume(e -> Mono.empty())
                .subscribe();
    }

    private void warmAll() {
        try {
            List<String> services = discoveryClient.getServices();
            log.info("网关预热开始，服务数={}", services.size());
            for (String service : services) {
                for (ServiceInstance instance : discoveryClient.getInstances(service)) {
                    warm(instance.getUri().toString(), service);
                }
            }
        } catch (Exception e) {
            log.warn("网关预热失败，不影响正常启动", e);
        }
    }

    private void warm(String baseUrl, String service) {
        webClientBuilder.build()
                .get()
                .uri(baseUrl + "/actuator/health")
                .exchangeToMono(resp -> {
                    // 只要服务有响应（200/401/404 都算），连接和实例就是通的
                    log.info("预热 {} 完成，status={}，地址={}", service, resp.statusCode(), baseUrl);
                    return resp.releaseBody();
                })
                .timeout(Duration.ofSeconds(5))
                .onErrorResume(e -> {
                    log.warn("预热 {} 超时/不可达，地址={}，原因={}", service, baseUrl, e.getMessage());
                    return Mono.empty();
                })
                .subscribe();
    }
}
