package com.petvaccine.vaccineservice.service;

import com.petvaccine.vaccineservice.dto.Dtos.TraceResult;

/**
 * 疫苗溯源：批次 → 疫苗基础信息 → 厂家 → 流通环节 → 接种记录 → 异常事件。
 * 溯源基于系统内部数据模型，不对接外部第三方溯源平台（externalData=false）。
 */
public interface TraceService {
    TraceResult trace(String batchNo);
}
