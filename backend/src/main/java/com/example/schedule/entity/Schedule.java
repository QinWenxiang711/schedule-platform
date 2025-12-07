package com.example.schedule.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "schedule")
public class Schedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    private LocalDateTime startTime;
    private LocalDateTime endTime;

    @Column(nullable = false)
    private String status; // DRAFT, PUBLISHED

    @Column(name = "like_count")
    private Integer likeCount = 0;

    @Column(nullable = false)
    private Boolean published = false; // 是否在平台上发布

    private LocalDateTime createTime;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // 导入相关字段
    @Column(name = "source_user_id")
    private Long sourceUserId; // 原作者ID（当导入时设置）

    @Column(name = "original_schedule_id")
    private Long originalScheduleId; // 原日程ID（当导入时设置）

    @Column(name = "is_imported", columnDefinition = "boolean default false")
    private Boolean isImported = false; // 是否为导入的日程

    @PrePersist
    protected void onCreate() {
        createTime = LocalDateTime.now();
        if (status == null) {
            status = "DRAFT";
        }
        if (published == null) {
            published = false;
        }
        if (isImported == null) {
            isImported = false;
        }
    }
}
