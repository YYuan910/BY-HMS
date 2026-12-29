package com.bycd.appointment.mapper;

import com.bycd.dto.DailyStatDTO;
import com.bycd.dto.HospitalStatDTO;
import com.bycd.dto.PlatformMonitorDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface PlatformMonitorMapper {

    @Select("<script>SELECT COUNT(*) AS total_appointments, " +
            "SUM(CASE WHEN status = 1 THEN 1 ELSE 0 END) AS waiting_count, " +
            "SUM(CASE WHEN status = 2 THEN 1 ELSE 0 END) AS checked_in_count, " +
            "SUM(CASE WHEN status = 3 THEN 1 ELSE 0 END) AS visited_count, " +
            "SUM(CASE WHEN status = 4 THEN 1 ELSE 0 END) AS cancelled_count, " +
            "SUM(CASE WHEN status = 5 THEN 1 ELSE 0 END) AS no_show_count, " +
            "SUM(CASE WHEN status = 6 THEN 1 ELSE 0 END) AS closed_count " +
            "FROM appointment WHERE visit_date BETWEEN #{start} AND #{end} " +
            "<if test='hospitalId != null'>AND hospital_id = #{hospitalId}</if></script>")
    PlatformMonitorDTO selectTotals(@Param("start") LocalDate start,
                                    @Param("end") LocalDate end,
                                    @Param("hospitalId") Long hospitalId);

    @Select("<script>SELECT hospital_id AS hospital_id, COUNT(*) AS total_appointments, " +
            "SUM(CASE WHEN status = 4 THEN 1 ELSE 0 END) AS cancelled_count, " +
            "SUM(CASE WHEN status = 5 THEN 1 ELSE 0 END) AS no_show_count, " +
            "SUM(CASE WHEN status = 3 THEN 1 ELSE 0 END) AS visited_count, " +
            "SUM(CASE WHEN status = 6 THEN 1 ELSE 0 END) AS closed_count " +
            "FROM appointment WHERE visit_date BETWEEN #{start} AND #{end} " +
            "<if test='hospitalId != null'>AND hospital_id = #{hospitalId}</if> " +
            "GROUP BY hospital_id</script>")
    List<HospitalStatDTO> selectHospitalStats(@Param("start") LocalDate start,
                                              @Param("end") LocalDate end,
                                              @Param("hospitalId") Long hospitalId);

    @Select("<script>SELECT COUNT(*) FROM violation_record " +
            "WHERE violation_date BETWEEN #{start} AND #{end} AND status = 1 " +
            "<if test='hospitalId != null'>AND hospital_id = #{hospitalId}</if></script>")
    Integer countViolations(@Param("start") LocalDate start,
                            @Param("end") LocalDate end,
                            @Param("hospitalId") Long hospitalId);

    @Select("<script>SELECT hospital_id AS hospital_id, COUNT(*) AS violation_count FROM violation_record " +
            "WHERE violation_date BETWEEN #{start} AND #{end} AND status = 1 " +
            "<if test='hospitalId != null'>AND hospital_id = #{hospitalId}</if> " +
            "GROUP BY hospital_id</script>")
    List<HospitalStatDTO> selectHospitalViolations(@Param("start") LocalDate start,
                                                   @Param("end") LocalDate end,
                                                   @Param("hospitalId") Long hospitalId);

    @Select("<script>SELECT visit_date AS stat_date, COUNT(*) AS total_appointments, " +
            "SUM(CASE WHEN status = 4 THEN 1 ELSE 0 END) AS cancelled_count, " +
            "SUM(CASE WHEN status = 5 THEN 1 ELSE 0 END) AS no_show_count " +
            "FROM appointment WHERE visit_date BETWEEN #{start} AND #{end} " +
            "<if test='hospitalId != null'>AND hospital_id = #{hospitalId}</if> " +
            "GROUP BY visit_date ORDER BY visit_date</script>")
    List<DailyStatDTO> selectDailyStats(@Param("start") LocalDate start,
                                        @Param("end") LocalDate end,
                                        @Param("hospitalId") Long hospitalId);

    @Select("<script>SELECT violation_date AS stat_date, COUNT(*) AS violation_count FROM violation_record " +
            "WHERE violation_date BETWEEN #{start} AND #{end} AND status = 1 " +
            "<if test='hospitalId != null'>AND hospital_id = #{hospitalId}</if> " +
            "GROUP BY violation_date ORDER BY violation_date</script>")
    List<DailyStatDTO> selectDailyViolations(@Param("start") LocalDate start,
                                             @Param("end") LocalDate end,
                                             @Param("hospitalId") Long hospitalId);

    @Select("<script>SELECT COUNT(*) FROM blacklist WHERE status = 1 AND start_at &lt;= NOW() AND end_at &gt;= NOW() " +
            "<if test='hospitalId != null'>AND 1 = 0</if></script>")
    Integer countActiveBlacklist(@Param("hospitalId") Long hospitalId);
}
