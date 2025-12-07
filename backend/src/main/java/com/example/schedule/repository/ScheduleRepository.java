package com.example.schedule.repository;

import com.example.schedule.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    @Query("SELECT s FROM Schedule s WHERE s.user.id = ?1 ORDER BY s.createTime DESC")
    List<Schedule> findByUserId(Long userId);
    
    List<Schedule> findByStatus(String status);
    
    // 修改：按创建时间降序，最新发布的在前
    @Query("SELECT s FROM Schedule s WHERE s.status = :status AND s.published = true ORDER BY s.createTime DESC")
    List<Schedule> findByStatusAndPublishedTrue(@Param("status") String status);
    
    @Query("SELECT s FROM Schedule s WHERE s.status = :status AND s.published = true " +
           "AND (LOWER(s.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(s.content) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(s.user.username) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(s.user.nickname) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "ORDER BY s.createTime DESC")
    List<Schedule> findByStatusAndPublishedTrueAndTitleOrContent(@Param("status") String status, @Param("keyword") String keyword);
    
    @Query("SELECT s FROM Schedule s WHERE s.user.id = :userId AND s.status = :status ORDER BY s.createTime DESC")
    List<Schedule> findByUserIdAndStatus(@Param("userId") Long userId, @Param("status") String status);
    
    @Query("SELECT s FROM Schedule s WHERE s.user.id = :userId AND s.published = true ORDER BY s.createTime DESC")
    List<Schedule> findByUserIdAndPublishedTrue(@Param("userId") Long userId);
}


