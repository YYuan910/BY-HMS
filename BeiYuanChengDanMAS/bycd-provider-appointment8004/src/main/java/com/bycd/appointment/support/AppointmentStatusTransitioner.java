package com.bycd.appointment.support;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.bycd.appointment.entity.Appointment;
import com.bycd.appointment.entity.AppointmentLog;
import com.bycd.appointment.enums.AppointmentStatus;
import com.bycd.appointment.mapper.AppointmentLogMapper;
import com.bycd.appointment.mapper.AppointmentMapper;
import com.bycd.exception.BusinessException;
import com.bycd.result.ReturnCodeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

/**
 * @author 贝利亚大王
 * @desc 预约状态流转执行器：<b>所有</b>状态变更的唯一入口。
 *
 * <p>把三件事绑在一起做，避免各处手写漏掉某一步：</p>
 * <ol>
 *     <li><b>校验</b>：查状态机，非法跳转直接抛 {@code APPOINTMENT_STATUS_ERROR}</li>
 *     <li><b>并发控制</b>：{@code UPDATE ... WHERE id=? AND status=?}，
 *         更新行数为 0 就说明被别的请求抢先改了，同样按状态错误处理</li>
 *     <li><b>留痕</b>：同一个事务里写 {@code appointment_log}，
 *         保证"状态变了但没流水"这种情况不可能出现</li>
 * </ol>
 *
 * <p>为什么不用乐观锁版本号：预约单的状态变更都是"按当前状态条件更新"，
 * {@code WHERE status = 旧值} 本身就是最贴合业务的乐观控制。</p>
 *
 * @date 2026/11/15 22:35
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentStatusTransitioner {

    private final AppointmentMapper appointmentMapper;
    private final AppointmentLogMapper appointmentLogMapper;

    /**
     * 执行一次状态流转。
     *
     * @param appointmentId 预约ID
     * @param from          期望的当前状态，null 表示不限定（仅系统级兜底使用）
     * @param to            目标状态
     * @param operatorType  操作者类型：1居民 2医生 3医院管理员 4平台管理员 5系统
     * @param operatorId    操作者ID，系统操作填 0
     * @param operatorName  操作者名称，可为 null
     * @param remark        变更说明，会写进流水给用户看
     * @param extraFields   附加字段更新（如 checkinAt、cancelReason），可为 null
     * @throws BusinessException 状态机不允许该流转，或并发下已被他人修改
     */
    public void transition(Long appointmentId,
                           AppointmentStatus from,
                           AppointmentStatus to,
                           Integer operatorType,
                           Long operatorId,
                           String operatorName,
                           String remark,
                           Consumer<LambdaUpdateWrapper<Appointment>> extraFields) {

        // 1. 状态机校验：非法跳转不碰数据库
        if (from != null && !from.canTransitionTo(to.getCode())) {
            log.warn("非法状态流转，appointmentId={}, {} -> {}", appointmentId, from, to);
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_STATUS_ERROR,
                    from.getDesc() + "不能变更为" + to.getDesc());
        }

        // 2. 条件更新：WHERE status = from，天然防并发
        LambdaUpdateWrapper<Appointment> update = Wrappers.<Appointment>lambdaUpdate()
                .eq(Appointment::getId, appointmentId)
                .eq(from != null, Appointment::getStatus, from == null ? null : from.getCode())
                .set(Appointment::getStatus, to.getCode());
        if (extraFields != null) {
            extraFields.accept(update);
        }

        int updated = appointmentMapper.update(null, update);
        if (updated == 0) {
            // 要么记录不存在，要么状态已被改掉（并发重复操作）
            log.info("状态流转未生效，可能已被并发修改，appointmentId={}, {} -> {}",
                    appointmentId, from, to);
            throw new BusinessException(ReturnCodeEnum.APPOINTMENT_STATUS_ERROR);
        }

        // 3. 留痕
        appointmentLogMapper.insert(new AppointmentLog(
                null,
                appointmentId,
                from == null ? null : from.getCode(),
                to.getCode(),
                operatorType,
                operatorId,
                operatorName,
                remark,
                null
        ));
    }
}
