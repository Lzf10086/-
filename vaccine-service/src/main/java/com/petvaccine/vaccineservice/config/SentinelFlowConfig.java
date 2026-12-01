package com.petvaccine.vaccineservice.config;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Sentinel 本地流控：限制溯源查询 QPS，防止批量拉取拖垮服务。
 */
@Configuration
public class SentinelFlowConfig {

    public static final String RES_TRACE = "vaccine:trace";

    @Value("${petvaccine.sentinel.trace-qps:50}")
    private double traceQps;

    @PostConstruct
    public void init() {
        FlowRule rule = new FlowRule(RES_TRACE);
        rule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        rule.setCount(traceQps);
        FlowRuleManager.loadRules(List.of(rule));
    }
}
