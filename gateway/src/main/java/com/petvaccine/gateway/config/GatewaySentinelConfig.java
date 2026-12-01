package com.petvaccine.gateway.config;

import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayFlowRule;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayRuleManager;
import com.alibaba.csp.sentinel.adapter.gateway.sc.SentinelGatewayFilter;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.BlockRequestHandler;
import com.alibaba.csp.sentinel.adapter.gateway.sc.callback.GatewayCallbackManager;
import jakarta.annotation.PostConstruct;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.Set;

/**
 * 网关层流量控制：按路由维度限流，超限返回统一的 JSON 提示。
 */
@Configuration
public class GatewaySentinelConfig {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public GlobalFilter sentinelGatewayFilter() {
        return new SentinelGatewayFilter();
    }

    @PostConstruct
    public void init() {
        GatewayCallbackManager.setBlockHandler(blockHandler());
        GatewayRuleManager.loadRules(gatewayRules());
    }

    private Set<GatewayFlowRule> gatewayRules() {
        Set<GatewayFlowRule> rules = new HashSet<>();
        rules.add(rule("user-service", 80));
        rules.add(rule("pet-service", 100));
        rules.add(rule("vaccine-service", 100));
        rules.add(rule("reminder-service", 60));
        return rules;
    }

    private GatewayFlowRule rule(String routeId, int qps) {
        GatewayFlowRule rule = new GatewayFlowRule(routeId);
        rule.setCount(qps);
        rule.setIntervalSec(1);
        return rule;
    }

    private BlockRequestHandler blockHandler() {
        return (ServerWebExchange exchange, Throwable t) -> ServerResponse.status(HttpStatus.TOO_MANY_REQUESTS)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"success\":false,\"message\":\"请求过于频繁，请稍后重试\",\"data\":null}");
    }
}
