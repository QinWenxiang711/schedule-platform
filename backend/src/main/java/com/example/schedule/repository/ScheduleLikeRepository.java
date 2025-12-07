package com.example.schedule.repository;

import com.example.schedule.entity.ScheduleLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ScheduleLikeRepository extends JpaRepository<ScheduleLike, Long> {
    Optional<ScheduleLike> findByScheduleIdAndUserId(Long scheduleId, Long userId);
    long countByScheduleId(Long scheduleId);
    void deleteByScheduleId(Long scheduleId);
}
