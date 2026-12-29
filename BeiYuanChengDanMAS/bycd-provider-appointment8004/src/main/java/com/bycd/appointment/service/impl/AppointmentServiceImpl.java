package com.bycd.appointment.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.apis.HospitalSlotFeignApi;
import com.bycd.apis.UserInternalFeignApi;
import com.bycd.appointment.config.AppointmentConfigResolver;
import com.bycd.appointment.config.AppointmentProperties;
import com.bycd.appointment.dto.AppointmentListQueryDto;
import com.bycd.appointment.dto.CreateAppointmentDto;
import com.bycd.appointment.entity.Appointment;
import com.bycd.appointment.entity.AppointmentLog;
import com.bycd.appointment.entity.Blacklist;
import com.bycd.appointment.enums.AppointmentStatus;
import com.bycd.appointment.mapper.AppointmentLogMapper;
import com.bycd.appointment.mapper.AppointmentMapper;
import com.bycd.appointment.mapper.BlacklistMapper;
import com.bycd.appointment.service.AppointmentService;
import com.bycd.appointment.support.AppointmentEnricher;
import com.bycd.appointment.support.AppointmentNoGenerator;
import com.bycd.appointment.support.AppointmentOperatorContext;
import com.bycd.appointment.support.AppointmentProgressAssembler;
import com.bycd.appointment.support.AppointmentQueryBuilder;
import com.bycd.appointment.support.AppointmentStatusTransitioner;
import com.bycd.appointment.support.AppointmentVoAssembler;
import com.bycd.appointment.support.PickupCodeGenerator;
import com.bycd.appointment.vo.AppointmentDetailVO;
import com.bycd.appointment.vo.AppointmentListItemVO;
import com.bycd.appointment.vo.AppointmentLogVO;
import com.bycd.appointment.vo.AppointmentProgressVO;
import com.bycd.appointment.vo.AppointmentStatusStatVO;
import com.bycd.appointment.vo.AppointmentVO;
import com.bycd.appointment.vo.DoctorWorkbenchVO;
import com.bycd.dto.ScheduleAppointmentDTO;
import com.bycd.dto.SlotInfoDTO;
import com.bycd.dto.SlotLockDTO;
import com.bycd.dto.VisitPersonDTO;
import com.bycd.exception.BusinessException;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import com.bycd.util.ResultDataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author Yuan
 * @desc 预约单服务。
 *
 * <p>创建流程：校验就诊人 → 查号源 → 黑名单/同院限制 → 锁定号源 → 落单 → 写流水。
 * 锁号成功后任何异常都会释放号源，避免号被白扣。</p>
 *
 * <p>查询流程（列表 / 跟踪 / 详情）统一遵循两步：</p>
 * <ol>
 *     <li><b>鉴权</b>：用 {@code appointment.patient_id} 比对当前账号的居民ID，
 *         不属于本人一律当作不存在，防止用自增 ID 探测他人单号</li>
 *     <li><b>组装</b>：Service 只取数，字段拼装交给 {@code AppointmentVoAssembler}</li>
 * </ol>
 *
 * @date 2026/11/12 16:30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    /** 默认分页大小，防止前端传 0 或超大值 */
    private static final long DEFAULT_PAGE_SIZE = 10L;
    /** 单页最大条数 */
    private static final long MAX_PAGE_SIZE = 50L;

    private final AppointmentMapper appointmentMapper;
    private final AppointmentLogMapper appointmentLogMapper;
    private final BlacklistMapper blacklistMapper;
    private final UserInternalFeignApi userInternalFeignApi;
    private final HospitalSlotFeignApi hospitalSlotFeignApi;
    private final AppointmentProperties properties;
    private final AppointmentConfigResolver configResolver;
    private final AppointmentNoGenerator appointmentNoGenerator;
    private final PickupCodeGenerator pickupCodeGenerator;
    private final StringRedisTemplate redisTemplate;
    private final AppointmentEnricher enricher;
    private final AppointmentVoAssembler assembler;
    private final AppointmentQueryBuilder queryBuilder;
    private final AppointmentProgressAssembler progressAssembler;
    private final AppointmentStatusTransitioner statusTransitioner;
    private final AppointmentOperatorContext operatorContext;

    /* ==================== 创建 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppointmentVO create(CreateAppointmentDto dto) {
        Long accountId = StpUtil.getLoginIdAsLong();

        // 1. 幂等：同一账号 + 同一就诊人 + 同一时段，10 分钟内只允许一次
        String idemKey = "appt:idem:" + accountId + ":" + dto.getVisitPersonId() + ":" + dto.getSlotId();
        Boolean first = redisTemplate.opsForValue().setIfAbsent(
                idemKey, "1", Duration.ofSeconds(properties.getIdempotentSeconds()));
        if (!Boolean.TRUE.equals(first)) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_DUPLICATED);
        }

        boolean locked = false;
        try {
            // 2. 就诊人必须属于当前账号
            VisitPersonDTO person = ResultDataUtils.getData(
                    userInternalFeignApi.getVisitPerson(dto.getVisitPersonId(), accountId));
            if (person == null) {
                throw new BusinessException(ReturnCodeEnum.VISIT_PERSON_NOT_FOUND);
            }

            // 3. 号源基础信息
            SlotInfoDTO slot = ResultDataUtils.getData(
                    hospitalSlotFeignApi.getSlot(dto.getSlotId()));
            if (slot == null) {
                throw new BusinessException(ReturnCodeEnum.SLOT_NOT_FOUND);
            }

            // 3.1 时段必须还没开始，防止绕过前端直接调接口约到过去的号
            if (slot.getSlotStartAt() == null
                    || !slot.getSlotStartAt().isAfter(LocalDateTime.now())) {
                throw new BusinessException(ReturnCodeEnum.SLOT_EXPIRED);
            }

            // 4. 黑名单 & 同院限制
            checkBlacklist(person.getPatientId());
            checkSameHospitalLimit(person.getPatientId(), slot.getHospitalId());

            // 5. 锁定号源（医院服务原子扣减），返回队列号
            SlotLockDTO lock = ResultDataUtils.getData(
                    hospitalSlotFeignApi.lock(dto.getSlotId()));
            locked = true;

            // 6. 落单
            Appointment appointment = Appointment.builder()
                    .appointmentNo(appointmentNoGenerator.next())
                    .hospitalId(slot.getHospitalId())
                    .deptId(slot.getDeptId())
                    .doctorId(slot.getDoctorId())
                    .scheduleId(slot.getScheduleId())
                    .slotId(slot.getSlotId())
                    .patientId(person.getPatientId())
                    .visitPersonId(person.getId())
                    .visitDate(slot.getWorkDate())
                    .period(slot.getPeriod())
                    .slotStartAt(slot.getSlotStartAt())
                    .slotEndAt(slot.getSlotEndAt())
                    .queueNo(lock.getQueueNo())
                    .pickupCode(generatePickupCode())
                    .feeCent(slot.getFeeCent())
                    .status(AppointmentStatus.WAITING.getCode())
                    .source(1)
                    .build();
            appointmentMapper.insert(appointment);

            // 7. 状态流水
            saveLog(appointment.getId(), null, AppointmentStatus.WAITING.getCode(),
                    1, accountId, "用户提交预约");

            return AppointmentVO.from(appointment);
        } catch (BusinessException e) {
            rollbackSlot(locked, dto.getSlotId(), idemKey);
            throw e;
        } catch (RuntimeException e) {
            log.error("创建预约失败，slotId={}", dto.getSlotId(), e);
            rollbackSlot(locked, dto.getSlotId(), idemKey);
            throw new BusinessException(ReturnCodeEnum.RC500, "预约失败，请稍后重试");
        }
    }

    /* ==================== 1. 预约列表（状态筛选） ==================== */

    @Override
    public PageResult<AppointmentListItemVO> myPage(AppointmentListQueryDto query) {
        AppointmentListQueryDto condition = normalize(query);

        Long accountId = StpUtil.getLoginIdAsLong();
        Long patientId = currentPatientId(accountId);
        if (patientId == null) {
            // 未实名：没有任何预约，返回空页而不是 403，前端 Tab 仍能正常渲染
            return PageResult.empty(condition.getPage(), condition.getSize());
        }

        Page<Appointment> page = appointmentMapper.selectPage(
                new Page<>(condition.getPage(), condition.getSize()),
                queryBuilder.build(patientId, condition));

        List<Appointment> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), page.getTotal(), page.getCurrent(), page.getSize());
        }

        // 一次批量补全本页所有名称，避免 N+1
        AppointmentEnricher.Enrichment enrichment = enricher.enrich(records);
        List<AppointmentListItemVO> items = records.stream()
                .map(appointment -> assembler.toListItem(appointment, enrichment))
                .toList();
        return PageResult.of(items, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public AppointmentStatusStatVO myStatusStat() {
        AppointmentStatusStatVO stat = new AppointmentStatusStatVO();

        Long accountId = StpUtil.getLoginIdAsLong();
        Long patientId = currentPatientId(accountId);
        if (patientId == null) {
            return stat;
        }

        // 一条 GROUP BY 拿到各状态数量，比 6 次 count 省 5 次往返
        List<Map<String, Object>> rows = appointmentMapper.selectMaps(
                new QueryWrapper<Appointment>()
                        .select("status", "COUNT(*) AS cnt")
                        .eq("patient_id", patientId)
                        .groupBy("status"));

        for (Map<String, Object> row : rows) {
            Integer status = toInt(row.get("status"));
            long count = toLong(row.get("cnt"));
            AppointmentStatus value = AppointmentStatus.of(status);
            if (value == null) {
                continue;
            }
            stat.setTotal(stat.getTotal() + count);
            switch (value) {
                case WAITING, CHECKED_IN -> stat.setPending(stat.getPending() + count);
                case VISITED -> stat.setVisited(stat.getVisited() + count);
                case CANCELLED -> {
                    stat.setCancelled(stat.getCancelled() + count);
                    stat.setInvalid(stat.getInvalid() + count);
                }
                case NO_SHOW -> {
                    stat.setNoShow(stat.getNoShow() + count);
                    stat.setInvalid(stat.getInvalid() + count);
                }
                case CLOSED -> {
                    stat.setClosed(stat.getClosed() + count);
                    stat.setInvalid(stat.getInvalid() + count);
                }
            }
        }
        return stat;
    }

    /* ==================== 2. 订单状态跟踪 ==================== */

    @Override
    public AppointmentProgressVO progress(Long id) {
        Appointment appointment = requireOwned(id);
        return progressAssembler.assemble(appointment, loadLogs(id));
    }

    @Override
    public List<AppointmentLogVO> logs(Long id) {
        // 先校验归属，避免拿别人的预约ID探测流水
        requireOwned(id);
        return assembler.toLogVos(loadLogs(id));
    }

    /* ==================== 3. 预约详情 ==================== */

    @Override
    public AppointmentDetailVO detail(Long id) {
        return assembleDetail(requireOwned(id));
    }

    @Override
    public AppointmentDetailVO detailForInternal(Long id) {
        if (id == null) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_NOT_FOUND);
        }
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_NOT_FOUND);
        }
        return assembleDetail(appointment);
    }

    /**
     * 详情组装：列表/详情/内部调用三条路都走它，保证字段口径一致
     */
    private AppointmentDetailVO assembleDetail(Appointment appointment) {
        List<AppointmentLog> logs = loadLogs(appointment.getId());
        AppointmentEnricher.Enrichment enrichment = enricher.enrich(appointment);

        // 只有还没失效的预约才回显取号密码，退号/违约后前端不应再展示
        AppointmentStatus status = AppointmentStatus.of(appointment.getStatus());
        boolean revealPickupCode = status == AppointmentStatus.WAITING
                || status == AppointmentStatus.CHECKED_IN;

        return assembler.toDetail(appointment, enrichment, logs, revealPickupCode);
    }

    /* ==================== 状态变更 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id, String reason) {
        Long accountId = StpUtil.getLoginIdAsLong();
        Appointment appointment = requireOwned(id, accountId);

        AppointmentStatus current = AppointmentStatus.of(appointment.getStatus());

        // 已退号：幂等返回，避免用户重复点击报错
        if (current == AppointmentStatus.CANCELLED) {
            return;
        }

        // 时间限制：就诊开始前 N 小时才可退。放在状态机之前，
        // 这样"待就诊但已过截止时间"能给出更准确的提示，而不是笼统的状态错误
        LocalDateTime deadline = progressAssembler.cancelDeadline(appointment);
        if (deadline != null && LocalDateTime.now().isAfter(deadline)) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_CANCEL_EXPIRED);
        }

        String cancelReason = StringUtils.hasText(reason) ? reason.trim() : "用户主动退号";

        // 状态机 + 条件更新 + 留痕，一次做完
        statusTransitioner.transition(
                id, current, AppointmentStatus.CANCELLED,
                1, accountId, null,
                "用户退号：" + cancelReason,
                update -> update
                        .set(Appointment::getCancelAt, LocalDateTime.now())
                        .set(Appointment::getCancelReason, cancelReason)
                        .set(Appointment::getCancelOperator, accountId));

        // 释放号源；失败只记录，不影响退号结果，由补偿任务兜底
        try {
            hospitalSlotFeignApi.release(appointment.getSlotId());
        } catch (Exception e) {
            log.error("退号释放号源失败，需人工补偿，appointmentId={}, slotId={}",
                    id, appointment.getSlotId(), e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkin(Long id) {
        Long accountId = StpUtil.getLoginIdAsLong();
        Appointment appointment = requireOwned(id, accountId);

        AppointmentStatus current = AppointmentStatus.of(appointment.getStatus());

        // 已取号：幂等返回
        if (current == AppointmentStatus.CHECKED_IN) {
            return;
        }
        if (current != AppointmentStatus.WAITING) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_STATUS_ERROR,
                    "只有待就诊的预约才能取号");
        }

        // 时间窗校验：就诊当天 00:00 ~ 就诊时段结束
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = progressAssembler.checkinDeadline(appointment);
        if (deadline != null && now.isAfter(deadline)) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_CHECKIN_EXPIRED);
        }
        LocalDateTime openAt = progressAssembler.checkinOpenAt(appointment);
        if (openAt != null && now.isBefore(openAt)) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_CHECKIN_NOT_STARTED);
        }

        statusTransitioner.transition(
                id, current, AppointmentStatus.CHECKED_IN,
                1, accountId, null, "用户到院取号",
                update -> update.set(Appointment::getCheckinAt, LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeVisit(Long id) {
        completeVisit(id, operatorContext.requireDoctorId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeVisit(Long id, Long doctorId) {
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_NOT_FOUND);
        }
        // 医生只能结束自己的接诊
        if (!Objects.equals(doctorId, appointment.getDoctorId())) {
            throw new BusinessException(ReturnCodeEnum.RC403, "只能操作自己的预约");
        }

        AppointmentStatus current = AppointmentStatus.of(appointment.getStatus());
        if (current == AppointmentStatus.VISITED) {
            return;
        }
        if (current != AppointmentStatus.CHECKED_IN) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_STATUS_ERROR,
                    "只有已取号的预约才能标记就诊完成");
        }

        statusTransitioner.transition(
                id, current, AppointmentStatus.VISITED,
                2, doctorId, null, "医生接诊完成",
                update -> update.set(Appointment::getVisitAt, LocalDateTime.now()));
    }

    @Override
    public Long countByDoctor(Long doctorId) {
        return appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getDoctorId, doctorId)
                .in(Appointment::getStatus,
                        AppointmentStatus.WAITING.getCode(),
                        AppointmentStatus.CHECKED_IN.getCode(),
                        AppointmentStatus.VISITED.getCode()));
    }

    /** ================= 私有方法 ================= */

    /**
     * 规范化分页参数：页码最小 1，每页限制在 1-50
     */
    private AppointmentListQueryDto normalize(AppointmentListQueryDto query) {
        AppointmentListQueryDto condition = query == null ? new AppointmentListQueryDto() : query;
        if (condition.getPage() < 1) {
            condition.setPage(1);
        }
        if (condition.getSize() < 1) {
            condition.setSize(DEFAULT_PAGE_SIZE);
        } else if (condition.getSize() > MAX_PAGE_SIZE) {
            condition.setSize(MAX_PAGE_SIZE);
        }
        return condition;
    }

    /**
     * 取当前登录账号对应的居民ID；未实名返回 null
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cancelBySchedule(Long scheduleId, String reason) {
        if (scheduleId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "排班ID不能为空");
        }
        String cancelReason = StringUtils.hasText(reason) ? reason : "医院停诊";
        List<Appointment> list = appointmentMapper.selectList(
                Wrappers.<Appointment>lambdaQuery()
                        .eq(Appointment::getScheduleId, scheduleId)
                        .in(Appointment::getStatus,
                                AppointmentStatus.WAITING.getCode(),
                                AppointmentStatus.CHECKED_IN.getCode()));

        int count = 0;
        for (Appointment appointment : list) {
            int updated = appointmentMapper.update(null, Wrappers.<Appointment>lambdaUpdate()
                    .eq(Appointment::getId, appointment.getId())
                    .eq(Appointment::getStatus, appointment.getStatus())
                    .set(Appointment::getStatus, AppointmentStatus.CANCELLED.getCode())
                    .set(Appointment::getCancelAt, LocalDateTime.now())
                    .set(Appointment::getCancelReason, cancelReason)
                    .set(Appointment::getCancelOperator, 0L));
            if (updated == 0) {
                continue;
            }

            appointmentLogMapper.insert(AppointmentLog.builder()
                    .appointmentId(appointment.getId())
                    .fromStatus(appointment.getStatus())
                    .toStatus(AppointmentStatus.CANCELLED.getCode())
                    .operatorType(5)
                    .operatorId(0L)
                    .remark(cancelReason)
                    .build());

            try {
                hospitalSlotFeignApi.release(appointment.getSlotId());
            } catch (Exception e) {
                log.error("停诊批量退号释放号源失败，appointmentId={}, slotId={}",
                        appointment.getId(), appointment.getSlotId(), e);
            }
            count++;
        }
        return count;
    }

        @Override
    public List<ScheduleAppointmentDTO> listActiveBySchedule(Long scheduleId) {
        if (scheduleId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "排班ID不能为空");
        }
        List<Appointment> list = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getScheduleId, scheduleId)
                .in(Appointment::getStatus,
                        AppointmentStatus.WAITING.getCode(),
                        AppointmentStatus.CHECKED_IN.getCode())
                .orderByAsc(Appointment::getSlotStartAt)
                .orderByAsc(Appointment::getId));
        return list.stream().map(item -> {
            ScheduleAppointmentDTO dto = new ScheduleAppointmentDTO();
            dto.setId(item.getId());
            dto.setSlotId(item.getSlotId());
            dto.setStatus(item.getStatus());
            dto.setQueueNo(item.getQueueNo());
            dto.setPatientId(item.getPatientId());
            dto.setVisitPersonId(item.getVisitPersonId());
            if (item.getSlotStartAt() != null) {
                dto.setSlotStartTime(item.getSlotStartAt().toLocalTime());
            }
            if (item.getSlotEndAt() != null) {
                dto.setSlotEndTime(item.getSlotEndAt().toLocalTime());
            }
            return dto;
        }).toList();
    }

    /**
     * 停诊替诊：把原排班预约整体迁移到替诊排班。
     *
     * 迁移前先校验每个时间段剩余号源，不够直接拒绝，避免迁移一半。
     * 迁移过程中先锁新号源再改预约，最后释放原号源；失败时释放已锁定的新号源。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int replaceBySchedule(Long oldScheduleId, Long newScheduleId, Long newDoctorId) {
        if (oldScheduleId == null || newScheduleId == null || newDoctorId == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "排班ID和医生ID不能为空");
        }
        List<Appointment> list = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getScheduleId, oldScheduleId)
                .in(Appointment::getStatus,
                        AppointmentStatus.WAITING.getCode(),
                        AppointmentStatus.CHECKED_IN.getCode())
                .orderByAsc(Appointment::getSlotStartAt)
                .orderByAsc(Appointment::getId));
        if (list.isEmpty()) {
            return 0;
        }

        List<SlotInfoDTO> newSlots = ResultDataUtils.getData(
                hospitalSlotFeignApi.listBySchedule(newScheduleId));
        if (newSlots == null || newSlots.isEmpty()) {
            throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_CAPACITY, "替诊排班没有可用时段");
        }
        Map<LocalTime, SlotInfoDTO> slotByStart = new HashMap<>();
        for (SlotInfoDTO slot : newSlots) {
            slotByStart.put(slot.getStartTime(), slot);
        }
        Map<LocalTime, Integer> demand = new HashMap<>();
        for (Appointment item : list) {
            demand.merge(item.getSlotStartAt().toLocalTime(), 1, Integer::sum);
        }
        for (Map.Entry<LocalTime, Integer> entry : demand.entrySet()) {
            SlotInfoDTO slot = slotByStart.get(entry.getKey());
            if (slot == null) {
                throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_CAPACITY,
                        "替诊排班缺少 " + entry.getKey() + " 时段");
            }
            int quota = slot.getQuota() == null ? 0 : slot.getQuota();
            int used = slot.getUsedCount() == null ? 0 : slot.getUsedCount();
            if (quota - used < entry.getValue()) {
                throw new BusinessException(ReturnCodeEnum.REPLACE_DOCTOR_CAPACITY,
                        "替诊排班 " + entry.getKey() + " 时段号源不足");
            }
        }

        List<Long> lockedSlots = new ArrayList<>();
        int migrated = 0;
        try {
            for (Appointment item : list) {
                SlotInfoDTO target = slotByStart.get(item.getSlotStartAt().toLocalTime());
                SlotLockDTO lock = ResultDataUtils.getData(
                        hospitalSlotFeignApi.lock(target.getSlotId()));
                lockedSlots.add(target.getSlotId());

                int updated = appointmentMapper.update(null, Wrappers.<Appointment>lambdaUpdate()
                        .eq(Appointment::getId, item.getId())
                        .in(Appointment::getStatus,
                                AppointmentStatus.WAITING.getCode(),
                                AppointmentStatus.CHECKED_IN.getCode())
                        .set(Appointment::getScheduleId, newScheduleId)
                        .set(Appointment::getSlotId, target.getSlotId())
                        .set(Appointment::getDoctorId, newDoctorId)
                        .set(Appointment::getQueueNo, lock.getQueueNo())
                        .set(Appointment::getSlotStartAt, target.getSlotStartAt())
                        .set(Appointment::getSlotEndAt, target.getSlotEndAt()));
                if (updated == 0) {
                    releaseQuietly(target.getSlotId());
                    lockedSlots.remove(target.getSlotId());
                    continue;
                }
                lockedSlots.remove(target.getSlotId());

                try {
                    hospitalSlotFeignApi.release(item.getSlotId());
                } catch (Exception e) {
                    log.error("替诊释放原号源失败，appointmentId={}, slotId={}",
                            item.getId(), item.getSlotId(), e);
                }

                appointmentLogMapper.insert(AppointmentLog.builder()
                        .appointmentId(item.getId())
                        .fromStatus(item.getStatus())
                        .toStatus(item.getStatus())
                        .operatorType(5)
                        .operatorId(0L)
                        .remark("停诊替诊，医生变更为 " + newDoctorId)
                        .build());
                migrated++;
            }
            return migrated;
        } catch (RuntimeException e) {
            for (Long slotId : lockedSlots) {
                releaseQuietly(slotId);
            }
            throw e;
        }
    }

    private void releaseQuietly(Long slotId) {
        try {
            hospitalSlotFeignApi.release(slotId);
        } catch (Exception e) {
            log.error("释放号源失败，slotId={}", slotId, e);
        }
    }

    @Override
    public PageResult<AppointmentListItemVO> doctorPage(Long doctorId, LocalDate date, Integer status,
                                                        long pageNum, long pageSize) {
        return doctorPageRange(doctorId, date, date, status, pageNum, pageSize);
    }

    @Override
    public PageResult<AppointmentListItemVO> doctorPageRange(Long doctorId, LocalDate startDate, LocalDate endDate,
                                                             Integer status, long pageNum, long pageSize) {
        if (doctorId == null) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        long current = pageNum < 1 ? 1 : pageNum;
        long size = pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        Page<Appointment> page = appointmentMapper.selectPage(
                new Page<>(current, size),
                Wrappers.<Appointment>lambdaQuery()
                        .eq(Appointment::getDoctorId, doctorId)
                        .ge(startDate != null, Appointment::getVisitDate, startDate)
                        .le(endDate != null, Appointment::getVisitDate, endDate)
                        .eq(status != null, Appointment::getStatus, status)
                        .orderByAsc(Appointment::getVisitDate)
                        .orderByAsc(Appointment::getSlotStartAt)
                        .orderByAsc(Appointment::getId));

        List<Appointment> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), page.getTotal(), page.getCurrent(), page.getSize());
        }
        AppointmentEnricher.Enrichment enrichment = enricher.enrich(records);
        List<AppointmentListItemVO> items = records.stream()
                .map(appointment -> assembler.toListItem(appointment, enrichment))
                .toList();
        return PageResult.of(items, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public DoctorWorkbenchVO doctorWorkbench(Long doctorId, LocalDate date) {
        if (doctorId == null) {
            throw new BusinessException(ReturnCodeEnum.RC403);
        }
        LocalDate day = date == null ? LocalDate.now() : date;
        DoctorWorkbenchVO vo = new DoctorWorkbenchVO();
        vo.setDate(day);
        vo.setTotal(countByDoctorAndDate(doctorId, day, null));
        vo.setWaiting(countByDoctorAndDate(doctorId, day, AppointmentStatus.WAITING.getCode()));
        vo.setCheckedIn(countByDoctorAndDate(doctorId, day, AppointmentStatus.CHECKED_IN.getCode()));
        vo.setVisited(countByDoctorAndDate(doctorId, day, AppointmentStatus.VISITED.getCode()));
        return vo;
    }

    @Override
    public PageResult<AppointmentListItemVO> managePage(Long hospitalId, LocalDate date, Integer status,
                                                        long pageNum, long pageSize) {
        return managePageRange(hospitalId, date, date, status, pageNum, pageSize);
    }

    @Override
    public PageResult<AppointmentListItemVO> managePageRange(Long hospitalId, LocalDate startDate, LocalDate endDate,
                                                             Integer status, long pageNum, long pageSize) {
        long current = pageNum < 1 ? 1 : pageNum;
        long size = pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        Page<Appointment> page = appointmentMapper.selectPage(
                new Page<>(current, size),
                Wrappers.<Appointment>lambdaQuery()
                        .eq(hospitalId != null, Appointment::getHospitalId, hospitalId)
                        .ge(startDate != null, Appointment::getVisitDate, startDate)
                        .le(endDate != null, Appointment::getVisitDate, endDate)
                        .eq(status != null, Appointment::getStatus, status)
                        .orderByAsc(Appointment::getVisitDate)
                        .orderByAsc(Appointment::getSlotStartAt)
                        .orderByAsc(Appointment::getId));

        List<Appointment> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), page.getTotal(), page.getCurrent(), page.getSize());
        }
        AppointmentEnricher.Enrichment enrichment = enricher.enrich(records);
        List<AppointmentListItemVO> items = records.stream()
                .map(appointment -> assembler.toListItem(appointment, enrichment))
                .toList();
        return PageResult.of(items, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public long manageCount(Long hospitalId, LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        Long count = appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(hospitalId != null, Appointment::getHospitalId, hospitalId)
                .eq(Appointment::getVisitDate, day));
        return count == null ? 0L : count;
    }

    private long countByDoctorAndDate(Long doctorId, LocalDate day, Integer status) {
        Long count = appointmentMapper.selectCount(
                Wrappers.<Appointment>lambdaQuery()
                        .eq(Appointment::getDoctorId, doctorId)
                        .eq(Appointment::getVisitDate, day)
                        .eq(status != null, Appointment::getStatus, status));
        return count == null ? 0L : count;
    }

    private Long currentPatientId(Long accountId) {
        return ResultDataUtils.getData(userInternalFeignApi.getPatientId(accountId));
    }

    /**
     * 查出预约单并校验归属。
     *
     * <p>归属判定用 {@code appointment.patientId}（下单居民），与列表筛选同源，
     * 不在请求链路里额外调用户服务 —— 既省一次 RPC，也不会因为就诊人被停用
     * 而让用户看不到自己的历史单。</p>
     *
     * <p>不通过时统一抛"预约不存在"而不是 403，避免用 ID 递增探测他人单号。</p>
     */
    private Appointment requireOwned(Long id) {
        return requireOwned(id, StpUtil.getLoginIdAsLong());
    }

    private Appointment requireOwned(Long id, Long accountId) {
        if (id == null) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_NOT_FOUND);
        }
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_NOT_FOUND);
        }

        Long patientId = currentPatientId(accountId);
        if (patientId == null || !Objects.equals(patientId, appointment.getPatientId())) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_NOT_FOUND);
        }
        return appointment;
    }

    private List<AppointmentLog> loadLogs(Long appointmentId) {
        return appointmentLogMapper.selectList(Wrappers.<AppointmentLog>lambdaQuery()
                .eq(AppointmentLog::getAppointmentId, appointmentId)
                .orderByAsc(AppointmentLog::getCreatedAt)
                .orderByAsc(AppointmentLog::getId));
    }

    private void checkBlacklist(Long patientId) {
        LocalDateTime now = LocalDateTime.now();
        Long count = blacklistMapper.selectCount(Wrappers.<Blacklist>lambdaQuery()
                .eq(Blacklist::getPatientId, patientId)
                .eq(Blacklist::getStatus, 1)
                .le(Blacklist::getStartAt, now)
                .ge(Blacklist::getEndAt, now));
        if (count != null && count > 0) {
            throw new BusinessException(ReturnCodeEnum.BLACKLISTED);
        }
    }

    private void checkSameHospitalLimit(Long patientId, Long hospitalId) {
        Long count = appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getPatientId, patientId)
                .eq(Appointment::getHospitalId, hospitalId)
                .in(Appointment::getStatus,
                        AppointmentStatus.WAITING.getCode(),
                        AppointmentStatus.CHECKED_IN.getCode()));
        if (count != null && count >= configResolver.sameHospitalLimit()) {
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_LIMIT_EXCEEDED);
        }
    }

    private String generatePickupCode() {
        for (int i = 0; i < 5; i++) {
            String code = pickupCodeGenerator.next();
            Long count = appointmentMapper.selectCount(
                    Wrappers.<Appointment>lambdaQuery().eq(Appointment::getPickupCode, code));
            if (count == null || count == 0) {
                return code;
            }
        }
        throw new BusinessException(ReturnCodeEnum.RC500, "取号密码生成失败，请重试");
    }

    private void saveLog(Long appointmentId, Integer fromStatus, Integer toStatus,
                         Integer operatorType, Long operatorId, String remark) {
        appointmentLogMapper.insert(new AppointmentLog(
                null,              // id
                appointmentId,     // appointmentId
                fromStatus,        // fromStatus
                toStatus,          // toStatus
                operatorType,      // operatorType
                operatorId,        // operatorId
                null,              // operatorName
                remark,            // remark
                null               // createdAt
        ));
    }

    private void rollbackSlot(boolean locked, Long slotId, String idemKey) {
        if (locked) {
            try {
                hospitalSlotFeignApi.release(slotId);
            } catch (Exception e) {
                log.error("释放号源失败，需人工处理，slotId={}", slotId, e);
            }
        }
        redisTemplate.delete(idemKey);
    }

    private Integer toInt(Object value) {
        return value instanceof Number number ? number.intValue() : null;
    }

    private long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}
