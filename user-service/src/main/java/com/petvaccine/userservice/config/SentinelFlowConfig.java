package com.petvaccine.userservice.config;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Sentinel 本地流控：保护登录接口免受高频爆破。
 */
@Configuration
public class SentinelFlowConfig {

    public static final String RES_LOGIN = "user:login";

    @Value("${petvaccine.sentinel.login-qps:20}")
    private double loginQps;

    @PostConstruct
    public void init() {
        FlowRule rule = new FlowRule(RES_LOGIN);
        rule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        rule.setCount(loginQps);
        FlowRuleManager.loadRules(List.of(rule));
    }
}
