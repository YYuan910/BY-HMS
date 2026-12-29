package com.bycd.appointment.controller;

import com.bycd.apis.AppointmentFeignApi;
import com.bycd.appointment.dto.AppointmentListQueryDto;
import com.bycd.appointment.dto.CancelAppointmentDto;
import com.bycd.appointment.dto.CreateAppointmentDto;
import com.bycd.appointment.service.AppointmentService;
import com.bycd.appointment.support.AppointmentToDtoConverter;
import com.bycd.appointment.vo.AppointmentDetailVO;
import com.bycd.appointment.vo.AppointmentListItemVO;
import com.bycd.appointment.vo.AppointmentLogVO;
import com.bycd.appointment.vo.AppointmentProgressVO;
import com.bycd.appointment.vo.AppointmentStatusStatVO;
import com.bycd.appointment.vo.AppointmentVO;
import com.bycd.dto.AppointmentDTO;
import com.bycd.result.PageResult;
import com.bycd.result.ResultData;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author Yuan
 * @desc 预约控制器。
 *
 * <p>三组能力：</p>
 * <ol>
 *     <li>{@code GET /appointment/list} —— 预约列表，支持状态/分组成员/日期/关键字筛选</li>
 *     <li>{@code GET /appointment/{id}/progress} —— 订单状态跟踪（进度时间轴 + 倒计时）</li>
 *     <li>{@code GET /appointment/{id}} —— 预约详情（聚合展示 + 操作权限）</li>
 * </ol>
 *
 * <p>{@code GET /appointment/{id}} 同时承担 {@link AppointmentFeignApi} 的契约，
 * 评价服务靠它读取预约信息，所以返回结构必须保持字段兼容。</p>
 *
 * @date 2026/11/12 16:32
 */
@Tag(name = "预约", description = "预约列表、状态跟踪、详情查看、取号退号")
@RestController
@RequestMapping("/appointment")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AppointmentToDtoConverter toDtoConverter;

    /* ==================== 创建 ==================== */

    @Operation(summary = "创建预约", description = "锁定号源并生成预约单，10 分钟内同号源不可重复提交")
    @PostMapping
    public ResultData<AppointmentVO> create(@RequestBody @Valid CreateAppointmentDto dto) {
        return ResultData.ok(appointmentService.create(dto));
    }

    /* ==================== 1. 预约列表（按状态筛选） ==================== */

    @Operation(summary = "我的预约列表",
            description = "支持精确状态码(1-6)、状态分组(PENDING/VISITED/CANCELLED/NO_SHOW/CLOSED/INVALID/ALL)、"
                    + "日期范围(TODAY/UPCOMING/HISTORY 或 visitDateFrom/To)、关键字(单号/取号密码)筛选")
    @GetMapping("/list")
    public ResultData<PageResult<AppointmentListItemVO>> list(@Valid AppointmentListQueryDto query) {
        return ResultData.ok(appointmentService.myPage(query));
    }

    @Operation(summary = "我的预约状态统计", description = "各状态数量，用于列表 Tab 角标；口径与列表筛选一致")
    @GetMapping("/stat")
    public ResultData<AppointmentStatusStatVO> stat() {
        return ResultData.ok(appointmentService.myStatusStat());
    }

    /* ==================== 2. 订单状态跟踪 ==================== */

    @Operation(summary = "订单状态跟踪",
            description = "返回进度时间轴（已完成/进行中/待完成节点）、状态说明、就诊与取号倒计时")
    @GetMapping("/{id}/progress")
    public ResultData<AppointmentProgressVO> progress(@PathVariable Long id) {
        return ResultData.ok(appointmentService.progress(id));
    }

    @Operation(summary = "状态流水", description = "真实的每一次状态变更记录，按时间正序")
    @GetMapping("/{id}/logs")
    public ResultData<List<AppointmentLogVO>> logs(@PathVariable Long id) {
        return ResultData.ok(appointmentService.logs(id));
    }

    /* ==================== 3. 预约详情 ==================== */

    @Operation(summary = "预约详情",
            description = "聚合医院/科室/医生/就诊人信息、就诊安排、费用、进度与可执行操作")
    @GetMapping("/{id}")
    public ResultData<AppointmentDetailVO> detail(@PathVariable Long id) {
        return ResultData.ok(appointmentService.detail(id));
    }

    /**
     * 兼容 {@link AppointmentFeignApi} 的旧契约路径：返回服务间共享 DTO。
     *
     * <p>评价服务早期按 {@code AppointmentDTO} 读取预约快照，这里保留一个显式路径，
     * 避免以后详情 VO 结构再变时又要动评价模块。</p>
     */
    @Operation(summary = "预约信息（服务间调用）", description = "返回 AppointmentDTO，供评价/消息服务读取")
    @GetMapping("/{id}/snapshot")
    public ResultData<AppointmentDTO> snapshot(@PathVariable Long id) {
        return ResultData.ok(toDtoConverter.toDto(appointmentService.detail(id)));
    }

    /* ==================== 状态变更 ==================== */

    @Operation(summary = "退号", description = "仅待就诊状态可退，需在就诊开始前N小时操作，退号后释放号源")
    @PostMapping("/{id}/cancel")
    public ResultData<Void> cancel(@PathVariable Long id,
                                   @RequestBody(required = false) CancelAppointmentDto dto) {
        appointmentService.cancel(id, dto == null ? null : dto.getReason());
        return ResultData.ok();
    }

    @Operation(summary = "到院取号", description = "待就诊 → 已取号；时间窗为就诊当天 00:00 至就诊时段结束")
    @PostMapping("/{id}/checkin")
    public ResultData<Void> checkin(@PathVariable Long id) {
        appointmentService.checkin(id);
        return ResultData.ok();
    }

    @Operation(summary = "标记就诊完成（医生端）",
            description = "已取号 → 已就诊；医生身份取自网关写入的 X-Doctor-Id，只能操作自己的预约")
    @PostMapping("/{id}/complete")
    public ResultData<Void> complete(@PathVariable Long id) {
        appointmentService.completeVisit(id);
        return ResultData.ok();
    }

    /* ==================== 医生侧 ==================== */

    @Operation(summary = "医生预约量统计", description = "统计某医生待就诊+已取号+已就诊的预约总数")
    @GetMapping("/count")
    public ResultData<Long> count(@RequestParam Long doctorId) {
        return ResultData.ok(appointmentService.countByDoctor(doctorId));
    }
}
