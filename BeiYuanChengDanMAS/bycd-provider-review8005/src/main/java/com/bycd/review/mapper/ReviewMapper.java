package com.bycd.review.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.bycd.review.entity.Review;
import com.bycd.review.mapper.row.ReviewSummaryRow;
import com.bycd.review.mapper.row.ReviewTagStatRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @Author: 贝利亚大王
 * @Date: 2026/11/12 10:49
 * @Description: 评价 Mapper：基础 CRUD 与医生/医院评分统计。
 */
@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

    @Select("""
            SELECT COUNT(*) AS total,
                   COALESCE(ROUND(AVG(score), 1), 0) AS avg_score,
                   COALESCE(SUM(CASE WHEN score = 1 THEN 1 ELSE 0 END), 0) AS score1_count,
                   COALESCE(SUM(CASE WHEN score = 2 THEN 1 ELSE 0 END), 0) AS score2_count,
                   COALESCE(SUM(CASE WHEN score = 3 THEN 1 ELSE 0 END), 0) AS score3_count,
                   COALESCE(SUM(CASE WHEN score = 4 THEN 1 ELSE 0 END), 0) AS score4_count,
                   COALESCE(SUM(CASE WHEN score = 5 THEN 1 ELSE 0 END), 0) AS score5_count
            FROM review
            WHERE status = 1 AND doctor_id = #{doctorId}
            """)
    ReviewSummaryRow selectDoctorSummary(@Param("doctorId") Long doctorId);

    @Select("""
            SELECT COUNT(*) AS total,
                   COALESCE(ROUND(AVG(score), 1), 0) AS avg_score,
                   COALESCE(SUM(CASE WHEN score = 1 THEN 1 ELSE 0 END), 0) AS score1_count,
                   COALESCE(SUM(CASE WHEN score = 2 THEN 1 ELSE 0 END), 0) AS score2_count,
                   COALESCE(SUM(CASE WHEN score = 3 THEN 1 ELSE 0 END), 0) AS score3_count,
                   COALESCE(SUM(CASE WHEN score = 4 THEN 1 ELSE 0 END), 0) AS score4_count,
                   COALESCE(SUM(CASE WHEN score = 5 THEN 1 ELSE 0 END), 0) AS score5_count
            FROM review
            WHERE status = 1 AND hospital_id = #{hospitalId}
            """)
    ReviewSummaryRow selectHospitalSummary(@Param("hospitalId") Long hospitalId);

    @Select("""
            SELECT t.id AS tag_id,
                   t.tag_name,
                   t.tag_type,
                   COUNT(*) AS tag_count
            FROM review_tag_rel rel
            JOIN review r ON r.id = rel.review_id
            JOIN review_tag t ON t.id = rel.tag_id
            WHERE r.status = 1 AND r.doctor_id = #{doctorId}
            GROUP BY t.id, t.tag_name, t.tag_type
            ORDER BY tag_count DESC, t.sort_no ASC
            LIMIT #{limit}
            """)
    List<ReviewTagStatRow> selectDoctorTagStats(@Param("doctorId") Long doctorId,
                                                @Param("limit") int limit);

    @Select("""
            SELECT t.id AS tag_id,
                   t.tag_name,
                   t.tag_type,
                   COUNT(*) AS tag_count
            FROM review_tag_rel rel
            JOIN review r ON r.id = rel.review_id
            JOIN review_tag t ON t.id = rel.tag_id
            WHERE r.status = 1 AND r.hospital_id = #{hospitalId}
            GROUP BY t.id, t.tag_name, t.tag_type
            ORDER BY tag_count DESC, t.sort_no ASC
            LIMIT #{limit}
            """)
    List<ReviewTagStatRow> selectHospitalTagStats(@Param("hospitalId") Long hospitalId,
                                                  @Param("limit") int limit);
}
