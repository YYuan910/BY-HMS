package com.bycd.appointment.service;

import com.bycd.appointment.dto.AppointmentListQueryDto;
import com.bycd.appointment.dto.CreateAppointmentDto;
import com.bycd.appointment.vo.AppointmentDetailVO;
import com.bycd.appointment.vo.AppointmentListItemVO;
import com.bycd.appointment.vo.AppointmentLogVO;
import com.bycd.appointment.vo.AppointmentProgressVO;
import com.bycd.appointment.vo.AppointmentStatusStatVO;
import com.bycd.appointment.vo.AppointmentVO;
import com.bycd.appointment.vo.DoctorWorkbenchVO;
import com.bycd.dto.ScheduleAppointmentDTO;
import com.bycd.result.PageResult;

import java.time.LocalDate;
import java.util.List;

/**
 * @author Yuan
 * @desc 预约单服务。
 * @date 2026/11/12 16:29
 */
public interface AppointmentService {

    AppointmentVO create(CreateAppointmentDto dto);

    /* ==================== 1. 预约列表（状态筛选） ==================== */

    /**
     * 我的预约列表：支持状态码 / 状态分组 / 日期范围 / 关键字筛选。
     *
     * @param query 筛选与分页条件
     * @return 分页结果，医院/科室/医生/就诊人名称已补全
     */
    PageResult<AppointmentListItemVO> myPage(AppointmentListQueryDto query);

    /**
     * 我的各状态预约数量，用于列表 Tab 角标。
     * 不受当前筛选条件影响，总是返回全量口径。
     */
    AppointmentStatusStatVO myStatusStat();

    /* ==================== 2. 订单状态跟踪 ==================== */

    /**
     * 订单状态跟踪：进度时间轴 + 倒计时 + 状态说明。
     */
    AppointmentProgressVO progress(Long id);

    /**
     * 状态流水（原始记录，按时间正序）
     */
    List<AppointmentLogVO> logs(Long id);

    /* ==================== 3. 预约详情 ==================== */

    /**
     * 预约详情：聚合医院/科室/医生/就诊人、进度与操作权限。
     */
    AppointmentDetailVO detail(Long id);

    /**
     * 内部服务读取预约详情，<b>不做归属校验</b>。
     *
     * <p>给评价服务、消息服务用：它们拿的是服务身份，没有居民登录态，
     * 归属判断由调用方基于返回的 patientId 自己做。
     * 只允许通过不进网关的 {@code /internal/**} 暴露。</p>
     */
    AppointmentDetailVO detailForInternal(Long id);

    /* ==================== 状态变更 ==================== */

    Long countByDoctor(Long doctorId);

    /**
     * 退号：本人待就诊的预约可退，退号后释放号源。
     *
     * <p>时间限制：必须早于"就诊开始时间 - cancelDeadlineHours"。</p>
     */
    void cancel(Long id, String reason);

    /**
     * 到院取号：待就诊 → 已取号。
     *
     * <p>时间窗：就诊当天 00:00 ~ 就诊时段结束。</p>
     */
    void checkin(Long id);

    /**
     * 医生标记就诊完成：已取号 → 已就诊。
     *
     * <p>医生身份取自网关写入的 {@code X-Doctor-Id}，只允许操作自己的预约。</p>
     */
    void completeVisit(Long id);

    /**
     * 医生标记就诊完成（内部使用，doctorId 由调用方解析后传入）
     */
    void completeVisit(Long id, Long doctorId);

    /**
     * 按排班批量退号（停诊时由医院服务调用）
     *
     * @return 实际退掉的预约数量
     */
    int cancelBySchedule(Long scheduleId, String reason);

    /**
     * 查询排班下的活跃预约，供停诊替诊使用
     */
    List<ScheduleAppointmentDTO> listActiveBySchedule(Long scheduleId);

    /**
     * 把原排班下的活跃预约迁移到替诊排班
     *
     * @return 实际迁移的预约数
     */
    int replaceBySchedule(Long oldScheduleId, Long newScheduleId, Long newDoctorId);

    /**
     * 医生端预约列表：按医生 + 日期 + 状态筛选
     */
    PageResult<AppointmentListItemVO> doctorPage(Long doctorId, LocalDate date, Integer status,
                                                 long pageNum, long pageSize);

    /**
     * 医生工作台当日概览
     */
    DoctorWorkbenchVO doctorWorkbench(Long doctorId, LocalDate date);

    /**
     * 医院端预约分页（本院）
     */
    PageResult<AppointmentListItemVO> managePage(Long hospitalId, LocalDate date, Integer status,
                                                 long pageNum, long pageSize);

    /**
     * 医院端当日预约数量
     */
    long manageCount(Long hospitalId, LocalDate date);

    /**
     * 医生端预约列表（日期区间）
     */
    PageResult<AppointmentListItemVO> doctorPageRange(Long doctorId, LocalDate startDate, LocalDate endDate,
                                                      Integer status, long pageNum, long pageSize);

    /**
     * 医院端预约列表（日期区间）
     */
    PageResult<AppointmentListItemVO> managePageRange(Long hospitalId, LocalDate startDate, LocalDate endDate,
                                                      Integer status, long pageNum, long pageSize);
}
