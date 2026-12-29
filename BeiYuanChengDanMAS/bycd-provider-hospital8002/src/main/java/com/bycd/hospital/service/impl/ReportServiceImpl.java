package com.bycd.hospital.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bycd.apis.AppointmentInternalFeignApi;
import com.bycd.apis.DoctorFeignApi;
import com.bycd.apis.UserInternalFeignApi;
import com.bycd.dto.AppointmentDTO;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.VisitPersonDTO;
import com.bycd.exception.BusinessException;
import com.bycd.hospital.dto.ReportQueryParam;
import com.bycd.hospital.dto.ReportSaveParam;
import com.bycd.hospital.entity.Department;
import com.bycd.hospital.entity.Hospital;
import com.bycd.hospital.entity.Report;
import com.bycd.hospital.entity.ReportItem;
import com.bycd.hospital.mapper.DepartmentMapper;
import com.bycd.hospital.mapper.HospitalMapper;
import com.bycd.hospital.mapper.ReportItemMapper;
import com.bycd.hospital.mapper.ReportMapper;
import com.bycd.hospital.mapper.row.ReportAbnormalRow;
import com.bycd.hospital.service.ReportService;
import com.bycd.hospital.support.ResidentIdentityResolver;
import com.bycd.hospital.vo.ReportDetailVO;
import com.bycd.hospital.vo.ReportItemVO;
import com.bycd.hospital.vo.ReportListItemVO;
import com.bycd.hospital.vo.ReportStatVO;
import com.bycd.result.PageResult;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author 贝利亚大王
 * @desc 检验检查报告服务实现。
 *
 * <p><b>可见性规则</b>：居民端只返回 {@code status=1 已发布} 且
 * {@code patient_id = 当前居民}的报告；待发布和已作废对患者不可见。</p>
 *
 * <p><b>降级策略</b>：医院/科室在本库直接查（零 RPC），医生名与就诊人名走 Feign
 * 批量补全，下游不可用时留空，绝不因为补名称失败而让报告列表 500。</p>
 *
 * @date 2026/11/15 23:08
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    /** 已发布 */
    private static final int STATUS_PUBLISHED = 1;
    /** 待发布 */
    private static final int STATUS_DRAFT = 0;
    /** 已作废 */
    private static final int STATUS_REVOKED = 2;

    private static final long DEFAULT_PAGE_SIZE = 10L;
    private static final long MAX_PAGE_SIZE = 50L;

    /** 类型：1检验 2检查 */
    private static final int TYPE_INSPECTION = 1;
    private static final int TYPE_EXAMINATION = 2;

    private final ReportMapper reportMapper;
    private final ReportItemMapper reportItemMapper;
    private final HospitalMapper hospitalMapper;
    private final DepartmentMapper departmentMapper;
    private final DoctorFeignApi doctorFeignApi;
    private final UserInternalFeignApi userInternalFeignApi;
    private final AppointmentInternalFeignApi appointmentInternalFeignApi;
    private final ResidentIdentityResolver identityResolver;

    /* ==================== 居民端 ==================== */

    @Override
    public PageResult<ReportListItemVO> myPage(ReportQueryParam param) {
        Long patientId = identityResolver.requirePatientId();
        ReportQueryParam query = param == null ? new ReportQueryParam() : param;
        long pageNum = normalizePageNum(query.getPage());
        long pageSize = normalizePageSize(query.getSize());

        // 日期区间反了就直说，不要静默返回空列表
        if (query.getDateFrom() != null && query.getDateTo() != null
                && query.getDateFrom().isAfter(query.getDateTo())) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "开始日期不能晚于结束日期");
        }

        String keyword = StringUtils.hasText(query.getKeyword()) ? query.getKeyword().trim() : null;

        var wrapper = Wrappers.<Report>lambdaQuery()
                .eq(Report::getPatientId, patientId)
                .eq(Report::getStatus, STATUS_PUBLISHED)
                .eq(query.getReportType() != null, Report::getReportType, query.getReportType())
                .eq(query.getVisitPersonId() != null, Report::getVisitPersonId, query.getVisitPersonId())
                .ge(query.getDateFrom() != null, Report::getReportDate, query.getDateFrom())
                .le(query.getDateTo() != null, Report::getReportDate, query.getDateTo());
        if (keyword != null) {
            wrapper.and(w -> w.like(Report::getTitle, keyword)
                    .or()
                    .like(Report::getReportNo, keyword));
        }
        wrapper.orderByDesc(Report::getReportDate).orderByDesc(Report::getId);

        Page<Report> page = reportMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Report> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), page.getTotal(), page.getCurrent(), page.getSize());
        }

        // 三项批量补全：医院、科室、就诊人 + 一次异常项聚合
        Map<Long, Hospital> hospitals = loadHospitals(records);
        Map<Long, Department> departments = loadDepartments(records);
        Map<Long, VisitPersonDTO> persons = loadVisitPersons(records);
        Map<Long, Long> abnormalCounts = loadAbnormalCounts(
                records.stream().map(Report::getId).toList());

        List<ReportListItemVO> items = records.stream()
                .map(report -> toListItem(report, hospitals, departments, persons, abnormalCounts))
                .toList();
        return PageResult.of(items, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public ReportDetailVO detail(Long id) {
        Long patientId = identityResolver.requirePatientId();
        Report report = requireVisible(id, patientId);
        return assembleDetail(report);
    }

    @Override
    public ReportStatVO myStat() {
        Long patientId = identityResolver.requirePatientId();
        ReportStatVO stat = new ReportStatVO();

        List<Report> all = reportMapper.selectList(Wrappers.<Report>lambdaQuery()
                .select(Report::getId, Report::getReportType, Report::getReportDate)
                .eq(Report::getPatientId, patientId)
                .eq(Report::getStatus, STATUS_PUBLISHED));
        if (all.isEmpty()) {
            return stat;
        }

        stat.setTotal(all.size());
        stat.setInspection(all.stream().filter(r -> Objects.equals(r.getReportType(), TYPE_INSPECTION)).count());
        stat.setExamination(all.stream().filter(r -> Objects.equals(r.getReportType(), TYPE_EXAMINATION)).count());
        stat.setLastReportDate(all.stream()
                .map(Report::getReportDate)
                .filter(Objects::nonNull)
                .max(java.util.Comparator.naturalOrder())
                .orElse(null));

        Map<Long, Long> abnormalCounts = loadAbnormalCounts(
                all.stream().map(Report::getId).toList());
        stat.setAbnormal(abnormalCounts.values().stream().filter(count -> count > 0).count());
        return stat;
    }

    /* ==================== 管理端 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ReportSaveParam param, Long scopeHospitalId) {
        if (param.getItems() == null || param.getItems().isEmpty()) {
            throw new BusinessException(ReturnCodeEnum.REPORT_ITEM_REQUIRED);
        }
        if (param.getReportType() != TYPE_INSPECTION && param.getReportType() != TYPE_EXAMINATION) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "报告类型只能是1（检验）或2（检查）");
        }

        // 科室必须存在，并据此确定医院（医院管理员只能录本院的）
        Department department = departmentMapper.selectById(param.getDeptId());
        if (department == null) {
            throw new BusinessException(ReturnCodeEnum.PARAM_ERROR, "出具科室不存在");
        }
        Long hospitalId = department.getHospitalId();
        if (scopeHospitalId != null && !Objects.equals(scopeHospitalId, hospitalId)) {
            throw new BusinessException(ReturnCodeEnum.RC403, "只能录入本院报告");
        }

        // 报告编号：不传就按 R + 时间戳生成；医院内唯一
        String reportNo = StringUtils.hasText(param.getReportNo())
                ? param.getReportNo().trim()
                : generateReportNo(hospitalId);
        Long exists = reportMapper.selectCount(Wrappers.<Report>lambdaQuery()
                .eq(Report::getHospitalId, hospitalId)
                .eq(Report::getReportNo, reportNo));
        if (exists != null && exists > 0) {
            throw new BusinessException(ReturnCodeEnum.REPORT_NO_DUPLICATED);
        }

        // 就诊人决定 patientId，避免报告挂错人
        VisitPersonDTO person = loadVisitPerson(param.getVisitPersonId());
        if (person == null) {
            throw new BusinessException(ReturnCodeEnum.VISIT_PERSON_NOT_FOUND);
        }

        ResidentIdentityResolver.Operator operator = identityResolver.current();

        Report report = new Report();
        report.setReportNo(reportNo);
        report.setHospitalId(hospitalId);
        report.setDeptId(param.getDeptId());
        report.setDoctorId(param.getDoctorId());
        report.setPatientId(person.getPatientId());
        report.setVisitPersonId(param.getVisitPersonId());
        report.setAppointmentId(param.getAppointmentId());
        report.setReportType(param.getReportType());
        report.setTitle(param.getTitle().trim());
        report.setReportDate(param.getReportDate());
        report.setConclusion(param.getConclusion());
        report.setFileUrl(param.getFileUrl());
        report.setStatus(STATUS_DRAFT);
        report.setCreatedBy(operator == null ? 0L : operator.accountId());
        reportMapper.insert(report);

        // 明细项：sortNo 不传就按提交顺序
        int index = 0;
        for (ReportSaveParam.Item item : param.getItems()) {
            ReportItem entity = new ReportItem();
            entity.setReportId(report.getId());
            entity.setItemCode(item.getItemCode());
            entity.setItemName(item.getItemName());
            entity.setResultValue(item.getResultValue());
            entity.setUnit(item.getUnit());
            entity.setRefRange(item.getRefRange());
            entity.setAbnormalFlag(normalizeFlag(item.getAbnormalFlag()));
            entity.setSortNo(item.getSortNo() == null ? index : item.getSortNo());
            reportItemMapper.insert(entity);
            index++;
        }
        return report.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id, Long scopeHospitalId) {
        Report report = requireManaged(id, scopeHospitalId);
        if (report.getStatus() != null && report.getStatus() == STATUS_PUBLISHED) {
            // 幂等：已发布直接返回
            return;
        }
        if (report.getStatus() != null && report.getStatus() == STATUS_REVOKED) {
            throw new BusinessException(ReturnCodeEnum.REPORT_STATUS_ERROR, "已作废的报告不能重新发布");
        }

        int updated = reportMapper.update(null, Wrappers.<Report>lambdaUpdate()
                .eq(Report::getId, id)
                .eq(Report::getStatus, STATUS_DRAFT)
                .set(Report::getStatus, STATUS_PUBLISHED)
                .set(Report::getPublishAt, LocalDateTime.now()));
        if (updated == 0) {
            throw new BusinessException(ReturnCodeEnum.REPORT_STATUS_ERROR);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revoke(Long id, Long scopeHospitalId) {
        Report report = requireManaged(id, scopeHospitalId);
        if (report.getStatus() != null && report.getStatus() == STATUS_REVOKED) {
            return;
        }

        int updated = reportMapper.update(null, Wrappers.<Report>lambdaUpdate()
                .eq(Report::getId, id)
                .ne(Report::getStatus, STATUS_REVOKED)
                .set(Report::getStatus, STATUS_REVOKED));
        if (updated == 0) {
            throw new BusinessException(ReturnCodeEnum.REPORT_STATUS_ERROR);
        }
    }

    /* ==================== 私有：查询与组装 ==================== */

    /**
     * 查报告并校验"是本人的且已发布"。
     *
     * <p>别人的报告、不存在的报告统一抛 REPORT_NOT_FOUND，
     * 不区分"存在但无权"和"不存在"，避免用 ID 探测。</p>
     */
    private Report requireVisible(Long id, Long patientId) {
        if (id == null) {
            throw new BusinessException(ReturnCodeEnum.REPORT_NOT_FOUND);
        }
        Report report = reportMapper.selectById(id);
        if (report == null || !Objects.equals(patientId, report.getPatientId())) {
            throw new BusinessException(ReturnCodeEnum.REPORT_NOT_FOUND);
        }
        if (report.getStatus() == null || report.getStatus() == STATUS_DRAFT) {
            throw new BusinessException(ReturnCodeEnum.REPORT_NOT_PUBLISHED);
        }
        if (report.getStatus() == STATUS_REVOKED) {
            throw new BusinessException(ReturnCodeEnum.REPORT_REVOKED);
        }
        return report;
    }

    /**
     * 管理端查报告并校验医院范围
     */
    private Report requireManaged(Long id, Long scopeHospitalId) {
        if (id == null) {
            throw new BusinessException(ReturnCodeEnum.REPORT_NOT_FOUND);
        }
        Report report = reportMapper.selectById(id);
        if (report == null) {
            throw new BusinessException(ReturnCodeEnum.REPORT_NOT_FOUND);
        }
        if (scopeHospitalId != null && !Objects.equals(scopeHospitalId, report.getHospitalId())) {
            throw new BusinessException(ReturnCodeEnum.RC403, "只能操作本院报告");
        }
        return report;
    }

    private ReportDetailVO assembleDetail(Report report) {
        ReportDetailVO vo = new ReportDetailVO();
        vo.setId(report.getId());
        vo.setReportNo(report.getReportNo());
        vo.setReportType(report.getReportType());
        vo.setReportTypeDesc(reportTypeDesc(report.getReportType()));
        vo.setTitle(report.getTitle());
        vo.setReportDate(report.getReportDate());
        vo.setPublishAt(report.getPublishAt());

        vo.setHospitalId(report.getHospitalId());
        Hospital hospital = report.getHospitalId() == null
                ? null : hospitalMapper.selectById(report.getHospitalId());
        if (hospital != null) {
            vo.setHospitalName(hospital.getName());
        }

        vo.setDeptId(report.getDeptId());
        Department department = report.getDeptId() == null
                ? null : departmentMapper.selectById(report.getDeptId());
        if (department != null) {
            vo.setDeptName(department.getDeptName());
        }

        vo.setDoctorId(report.getDoctorId());
        DoctorDTO doctor = loadDoctor(report.getDoctorId());
        if (doctor != null) {
            vo.setDoctorName(doctor.getDoctorName());
            vo.setDoctorTitle(doctor.getTitleName());
        }

        vo.setPatientId(report.getPatientId());
        vo.setVisitPersonId(report.getVisitPersonId());
        VisitPersonDTO person = loadVisitPerson(report.getVisitPersonId());
        if (person != null) {
            vo.setVisitPersonName(person.getPersonName());
            vo.setVisitPersonIdCardMask(person.getIdCardMask());
            vo.setVisitPersonGender(person.getGender());
            vo.setVisitPersonGenderDesc(genderDesc(person.getGender()));
        }

        // 关联预约：拿不到就只是不显示预约号，不影响报告本身
        vo.setAppointmentId(report.getAppointmentId());
        AppointmentDTO appointment = loadAppointment(report.getAppointmentId());
        if (appointment != null) {
            vo.setAppointmentNo(appointment.getAppointmentNo());
            vo.setAppointmentDate(appointment.getVisitDate());
        }

        vo.setConclusion(report.getConclusion());
        vo.setFileUrl(report.getFileUrl());
        vo.setStatus(report.getStatus());
        vo.setStatusDesc(statusDesc(report.getStatus()));

        List<ReportItem> items = reportItemMapper.selectList(Wrappers.<ReportItem>lambdaQuery()
                .eq(ReportItem::getReportId, report.getId())
                .orderByAsc(ReportItem::getSortNo)
                .orderByAsc(ReportItem::getId));
        List<ReportItemVO> itemVOs = items.stream().map(this::toItemVO).toList();
        vo.setItems(itemVOs);
        vo.setAbnormalCount(itemVOs.stream()
                .filter(item -> item.getAbnormalFlag() != null && item.getAbnormalFlag() > 0)
                .count());
        return vo;
    }

    private ReportListItemVO toListItem(Report report,
                                        Map<Long, Hospital> hospitals,
                                        Map<Long, Department> departments,
                                        Map<Long, VisitPersonDTO> persons,
                                        Map<Long, Long> abnormalCounts) {
        ReportListItemVO vo = new ReportListItemVO();
        vo.setId(report.getId());
        vo.setReportNo(report.getReportNo());
        vo.setReportType(report.getReportType());
        vo.setReportTypeDesc(reportTypeDesc(report.getReportType()));
        vo.setTitle(report.getTitle());
        vo.setReportDate(report.getReportDate());
        vo.setHospitalId(report.getHospitalId());
        vo.setDeptId(report.getDeptId());
        vo.setDoctorId(report.getDoctorId());
        vo.setVisitPersonId(report.getVisitPersonId());
        vo.setConclusion(report.getConclusion());
        vo.setHasFile(StringUtils.hasText(report.getFileUrl()));
        vo.setStatus(report.getStatus());
        vo.setStatusDesc(statusDesc(report.getStatus()));
        vo.setAbnormalCount(abnormalCounts.getOrDefault(report.getId(), 0L));

        Hospital hospital = hospitals.get(report.getHospitalId());
        vo.setHospitalName(hospital == null ? null : hospital.getName());
        Department department = departments.get(report.getDeptId());
        vo.setDeptName(department == null ? null : department.getDeptName());
        VisitPersonDTO person = persons.get(report.getVisitPersonId());
        vo.setVisitPersonName(person == null ? null : person.getPersonName());
        return vo;
    }

    private ReportItemVO toItemVO(ReportItem item) {
        ReportItemVO vo = new ReportItemVO();
        vo.setId(item.getId());
        vo.setItemCode(item.getItemCode());
        vo.setItemName(item.getItemName());
        vo.setResultValue(item.getResultValue());
        vo.setUnit(item.getUnit());
        vo.setRefRange(item.getRefRange());
        vo.setAbnormalFlag(item.getAbnormalFlag());
        vo.setAbnormalDesc(ReportItemVO.abnormalDesc(item.getAbnormalFlag()));
        vo.setSortNo(item.getSortNo());
        return vo;
    }

    /* ==================== 私有：批量补全（全部降级） ==================== */

    private Map<Long, Hospital> loadHospitals(List<Report> reports) {
        List<Long> ids = distinct(reports.stream().map(Report::getHospitalId).toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Hospital> map = new HashMap<>(ids.size());
        for (Hospital hospital : hospitalMapper.selectBatchIds(ids)) {
            map.put(hospital.getId(), hospital);
        }
        return map;
    }

    private Map<Long, Department> loadDepartments(List<Report> reports) {
        List<Long> ids = distinct(reports.stream().map(Report::getDeptId).toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Department> map = new HashMap<>(ids.size());
        for (Department department : departmentMapper.selectBatchIds(ids)) {
            map.put(department.getId(), department);
        }
        return map;
    }

    private Map<Long, VisitPersonDTO> loadVisitPersons(List<Report> reports) {
        List<Long> ids = distinct(reports.stream().map(Report::getVisitPersonId).toList());
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<VisitPersonDTO> list = userInternalFeignApi.listVisitPersons(ids).getData();
            if (list == null || list.isEmpty()) {
                return Collections.emptyMap();
            }
            Map<Long, VisitPersonDTO> map = new HashMap<>(list.size());
            list.forEach(person -> map.put(person.getId(), person));
            return map;
        } catch (Exception e) {
            log.warn("批量查询就诊人失败，降级为空，ids={}", ids, e);
            return Collections.emptyMap();
        }
    }

    /**
     * 批量算异常项数量：一次 GROUP BY，避免每行都 count
     */
    private Map<Long, Long> loadAbnormalCounts(List<Long> reportIds) {
        List<Long> ids = distinct(reportIds);
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<ReportAbnormalRow> rows = reportItemMapper.countAbnormalByReportIds(ids);
            if (rows == null || rows.isEmpty()) {
                return Collections.emptyMap();
            }
            Map<Long, Long> map = new HashMap<>(rows.size());
            for (ReportAbnormalRow row : rows) {
                if (row.getReportId() != null && row.getAbnormalCount() != null) {
                    map.put(row.getReportId(), row.getAbnormalCount());
                }
            }
            return map;
        } catch (Exception e) {
            log.warn("统计报告异常项失败，降级为0，ids={}", ids, e);
            return Collections.emptyMap();
        }
    }

    private DoctorDTO loadDoctor(Long doctorId) {
        if (doctorId == null) {
            return null;
        }
        try {
            return doctorFeignApi.getById(doctorId).getData();
        } catch (Exception e) {
            log.warn("查询医生信息失败，降级为空，doctorId={}", doctorId, e);
            return null;
        }
    }

    private VisitPersonDTO loadVisitPerson(Long visitPersonId) {
        if (visitPersonId == null) {
            return null;
        }
        try {
            List<VisitPersonDTO> list = userInternalFeignApi
                    .listVisitPersons(List.of(visitPersonId)).getData();
            if (list == null || list.isEmpty()) {
                return null;
            }
            return list.get(0);
        } catch (Exception e) {
            log.warn("查询就诊人失败，降级为空，visitPersonId={}", visitPersonId, e);
            return null;
        }
    }

    private AppointmentDTO loadAppointment(Long appointmentId) {
        if (appointmentId == null) {
            return null;
        }
        try {
            return appointmentInternalFeignApi.getSnapshot(appointmentId).getData();
        } catch (Exception e) {
            log.warn("查询关联预约失败，降级为空，appointmentId={}", appointmentId, e);
            return null;
        }
    }

    /* ==================== 私有：工具 ==================== */

    private List<Long> distinct(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .limit(200)
                .toList();
    }

    private String generateReportNo(Long hospitalId) {
        return "R" + hospitalId + System.currentTimeMillis();
    }

    private int normalizeFlag(Integer flag) {
        return flag != null && (flag == 1 || flag == 2) ? flag : 0;
    }

    private String reportTypeDesc(Integer type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case TYPE_INSPECTION -> "检验";
            case TYPE_EXAMINATION -> "检查";
            default -> null;
        };
    }

    private String statusDesc(Integer status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case STATUS_DRAFT -> "待发布";
            case STATUS_PUBLISHED -> "已发布";
            case STATUS_REVOKED -> "已作废";
            default -> null;
        };
    }

    private String genderDesc(Integer gender) {
        if (gender == null) {
            return null;
        }
        return switch (gender) {
            case 1 -> "男";
            case 2 -> "女";
            default -> "未知";
        };
    }

    private long normalizePageNum(long page) {
        return page < 1 ? 1 : page;
    }

    private long normalizePageSize(long size) {
        if (size < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
