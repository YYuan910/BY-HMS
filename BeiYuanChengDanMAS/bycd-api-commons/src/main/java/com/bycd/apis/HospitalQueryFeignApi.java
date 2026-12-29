package com.bycd.apis;

import com.bycd.dto.DepartmentDTO;
import com.bycd.dto.HospitalDTO;
import com.bycd.result.ResultData;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * @author 贝利亚大王
 * @desc 医院服务内部查询：按 ID 单个/批量取医院与科室信息。
 *
 * <p>预约的列表、详情、状态跟踪都要把 hospitalId、deptId 翻译成名称，
 * 逐条调用会放大成 N+1（10 条预约 = 20 次远程调用），所以统一走批量接口。</p>
 *
 * <p>路径前缀 {@code /internal} 不在网关路由表内，公网访问不到。</p>
 *
 * @date 2026/11/15 21:22
 */
@FeignClient(
        name = "bycd-provider-hospital",
        contextId = "hospitalQueryFeignApi",
        path = "/internal"
)
public interface HospitalQueryFeignApi {

    /**
     * 单个医院详情
     */
    @GetMapping("/hospital/{hospitalId}")
    ResultData<HospitalDTO> getHospital(@PathVariable("hospitalId") Long hospitalId);

    /**
     * 批量医院详情，ids 为空时不要调用
     */
    @GetMapping("/hospital/batch")
    ResultData<List<HospitalDTO>> listHospitals(@RequestParam("ids") List<Long> ids);

    /**
     * 单个科室详情
     */
    @GetMapping("/dept/{deptId}")
    ResultData<DepartmentDTO> getDepartment(@PathVariable("deptId") Long deptId);

    /**
     * 批量科室详情，ids 为空时不要调用
     */
    @GetMapping("/dept/batch")
    ResultData<List<DepartmentDTO>> listDepartments(@RequestParam("ids") List<Long> ids);
}
