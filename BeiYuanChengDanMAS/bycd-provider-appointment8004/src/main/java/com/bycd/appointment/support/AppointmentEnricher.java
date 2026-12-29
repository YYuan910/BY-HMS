package com.bycd.appointment.support;

import com.bycd.apis.DoctorFeignApi;
import com.bycd.apis.HospitalQueryFeignApi;
import com.bycd.apis.UserInternalFeignApi;
import com.bycd.appointment.entity.Appointment;
import com.bycd.dto.DepartmentDTO;
import com.bycd.dto.DoctorDTO;
import com.bycd.dto.HospitalDTO;
import com.bycd.dto.VisitPersonDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * @author 贝利亚大王
 * @desc 预约单展示信息补全器。
 *
 * <p>预约表里只存 hospitalId / deptId / doctorId / visitPersonId，列表和详情都要把它们
 * 翻译成名称。逐条调用会变成 N+1（10 条预约 = 40 次远程调用），所以这里统一：</p>
 * <ol>
 *     <li>收集本页所有 ID → 去重</li>
 *     <li>每个维度只发 1 次批量 Feign 调用</li>
 *     <li>组装成 Map 供调用方按 ID 取用</li>
 * </ol>
 *
 * <p><b>降级原则</b>：这些名称是"锦上添花"。下游服务挂了或超时，不能把整个列表 / 详情
 * 打成 500，这里吞掉异常返回空 Map，调用方拿不到名称就留空。</p>
 *
 * @date 2026/11/15 21:45
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentEnricher {

    private final HospitalQueryFeignApi hospitalQueryFeignApi;
    private final DoctorFeignApi doctorFeignApi;
    private final UserInternalFeignApi userInternalFeignApi;

    /**
     * 一次补全一批预约单需要的全部展示信息。
     *
     * @param appointments 本页预约单，允许为空
     * @return 各维度 ID → 信息的快照，永不为 null
     */
    public Enrichment enrich(Collection<Appointment> appointments) {
        if (appointments == null || appointments.isEmpty()) {
            return Enrichment.empty();
        }

        List<Long> hospitalIds = distinctIds(appointments, Appointment::getHospitalId);
        List<Long> deptIds = distinctIds(appointments, Appointment::getDeptId);
        List<Long> doctorIds = distinctIds(appointments, Appointment::getDoctorId);
        List<Long> visitPersonIds = distinctIds(appointments, Appointment::getVisitPersonId);

        return new Enrichment(
                loadHospitals(hospitalIds),
                loadDepartments(deptIds),
                loadDoctors(doctorIds),
                loadVisitPersons(visitPersonIds)
        );
    }

    /**
     * 单个 ID 的便捷版本，详情接口用；内部仍走批量逻辑。
     */
    public Enrichment enrich(Appointment appointment) {
        return enrich(Collections.singletonList(appointment));
    }

    /**
     * 按 ID 批量取医院，给"违约记录"这类不是预约单的场景复用。
     *
     * @param ids 医院ID集合，允许为空
     * @return ID → 医院信息，失败返回空 Map
     */
    public Map<Long, HospitalDTO> hospitalsByIds(Collection<Long> ids) {
        return loadHospitals(distinct(ids));
    }

    /**
     * 按 ID 批量取就诊人
     *
     * @param ids 就诊人ID集合，允许为空
     * @return ID → 就诊人信息，失败返回空 Map
     */
    public Map<Long, VisitPersonDTO> visitPersonsByIds(Collection<Long> ids) {
        return loadVisitPersons(distinct(ids));
    }

    private static List<Long> distinct(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /* ==================== 各维度加载 ==================== */

    private Map<Long, HospitalDTO> loadHospitals(List<Long> ids) {
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<HospitalDTO> list = hospitalQueryFeignApi.listHospitals(ids).getData();
            return toMap(list, HospitalDTO::getId);
        } catch (Exception e) {
            log.warn("批量查询医院信息失败，降级为空，ids={}", ids, e);
            return Collections.emptyMap();
        }
    }

    private Map<Long, DepartmentDTO> loadDepartments(List<Long> ids) {
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<DepartmentDTO> list = hospitalQueryFeignApi.listDepartments(ids).getData();
            return toMap(list, DepartmentDTO::getId);
        } catch (Exception e) {
            log.warn("批量查询科室信息失败，降级为空，ids={}", ids, e);
            return Collections.emptyMap();
        }
    }

    private Map<Long, DoctorDTO> loadDoctors(List<Long> ids) {
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<DoctorDTO> list = doctorFeignApi.listByIds(ids).getData();
            return toMap(list, DoctorDTO::getId);
        } catch (Exception e) {
            log.warn("批量查询医生信息失败，降级为空，ids={}", ids, e);
            return Collections.emptyMap();
        }
    }

    private Map<Long, VisitPersonDTO> loadVisitPersons(List<Long> ids) {
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<VisitPersonDTO> list = userInternalFeignApi.listVisitPersons(ids).getData();
            return toMap(list, VisitPersonDTO::getId);
        } catch (Exception e) {
            log.warn("批量查询就诊人信息失败，降级为空，ids={}", ids, e);
            return Collections.emptyMap();
        }
    }

    /* ==================== 工具方法 ==================== */

    private static List<Long> distinctIds(Collection<Appointment> appointments,
                                          Function<Appointment, Long> getter) {
        return appointments.stream()
                .map(getter)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private static <T> Map<Long, T> toMap(List<T> list, Function<T, Long> idGetter) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, T> map = new HashMap<>(list.size());
        for (T item : list) {
            Long id = idGetter.apply(item);
            if (id != null) {
                map.put(id, item);
            }
        }
        return map;
    }

    /**
     * 一批预约单的展示信息快照。
     */
    public record Enrichment(Map<Long, HospitalDTO> hospitals,
                             Map<Long, DepartmentDTO> departments,
                             Map<Long, DoctorDTO> doctors,
                             Map<Long, VisitPersonDTO> visitPersons) {

        public static Enrichment empty() {
            return new Enrichment(Collections.emptyMap(), Collections.emptyMap(),
                    Collections.emptyMap(), Collections.emptyMap());
        }

        public HospitalDTO hospital(Long id) {
            return id == null ? null : hospitals.get(id);
        }

        public DepartmentDTO department(Long id) {
            return id == null ? null : departments.get(id);
        }

        public DoctorDTO doctor(Long id) {
            return id == null ? null : doctors.get(id);
        }

        public VisitPersonDTO visitPerson(Long id) {
            return id == null ? null : visitPersons.get(id);
        }
    }
}
