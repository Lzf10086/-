package com.petvaccine.vaccineservice.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petvaccine.common.ApiResponse;
import com.petvaccine.vaccineservice.dto.Dtos.BatchRequest;
import com.petvaccine.vaccineservice.dto.Dtos.BatchView;
import com.petvaccine.vaccineservice.dto.Dtos.CirculationRequest;
import com.petvaccine.vaccineservice.dto.Dtos.CirculationView;
import com.petvaccine.vaccineservice.dto.Dtos.VaccineRequest;
import com.petvaccine.vaccineservice.dto.Dtos.VaccineView;
import java.util.List;

/** 疫苗基础信息、批次与流通记录管理（疫苗与批次数据标准化：唯一编码、唯一批号、必填厂家）。 */
public interface VaccineCatalogService {
    ApiResponse<Page<VaccineView>> pageVaccines(String keyword, long pageNo, long pageSize);

    List<VaccineView> listAllVaccines();

    VaccineView createVaccine(VaccineRequest req, Long operatorId);

    VaccineView updateVaccine(Long id, VaccineRequest req, Long operatorId);

    ApiResponse<Page<BatchView>> pageBatches(String keyword, long pageNo, long pageSize);

    List<BatchView> listActiveBatches();

    BatchView createBatch(BatchRequest req, Long operatorId);

    BatchView updateBatch(Long id, BatchRequest req, Long operatorId);

    ApiResponse<Page<CirculationView>> pageCirculation(String keyword, long pageNo, long pageSize);

    CirculationView createCirculation(CirculationRequest req, Long operatorId);
}
