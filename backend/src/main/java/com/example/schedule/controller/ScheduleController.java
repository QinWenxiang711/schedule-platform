package com.example.schedule.controller;

import com.example.schedule.entity.Schedule;
import com.example.schedule.entity.ScheduleLike;
import com.example.schedule.entity.User;
import com.example.schedule.repository.ScheduleRepository;
import com.example.schedule.repository.ScheduleLikeRepository;
import com.example.schedule.repository.CommentRepository;
import com.example.schedule.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/schedule")
@CrossOrigin(origins = "*")
public class ScheduleController {

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ScheduleLikeRepository scheduleLikeRepository;
    
    @Autowired
    private CommentRepository commentRepository;

    private Long getCurrentUserId(String userIdHeader) {
        return Long.parseLong(userIdHeader);
    }

    @PostMapping
    public Schedule createSchedule(@RequestBody Schedule schedule, @RequestHeader("X-User-Id") String userId) {
        User user = userRepository.findById(getCurrentUserId(userId)).orElseThrow();
        schedule.setUser(user);
        schedule.setStatus("DRAFT");
        schedule.setLikeCount(0);
        return scheduleRepository.save(schedule);
    }

    @GetMapping("/my")
    public List<Schedule> getMySchedules(@RequestHeader("X-User-Id") String userId) {
        return scheduleRepository.findByUserId(getCurrentUserId(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getScheduleById(@PathVariable Long id, @RequestHeader("X-User-Id") String userId) {
        try {
            Optional<Schedule> schedule = scheduleRepository.findById(id);
            if (schedule.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "日程不存在"));
            }
            
            Schedule s = schedule.get();
            // 验证权限：只能查看自己的日程或已发布的日程
            if (!s.getUser().getId().equals(getCurrentUserId(userId)) && !s.getPublished()) {
                return ResponseEntity.status(403).body(Map.of("error", "无权查看此日程"));
            }
            
            return ResponseEntity.ok(s);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "获取日程失败"));
        }
    }

    @GetMapping("/public")
    public List<Schedule> getPublicSchedules() {
        // 只返回已发布状态且已在平台发布的日程
        return scheduleRepository.findByStatusAndPublishedTrue("PUBLISHED");
    }

    @GetMapping("/search")
    public List<Schedule> searchSchedules(@RequestParam String keyword, @RequestHeader("X-User-Id") String userId) {
        try {
            // 搜索标题或内容中包含关键字的已发布日程
            List<Schedule> results = scheduleRepository.findByStatusAndPublishedTrueAndTitleOrContent("PUBLISHED", keyword);
            return results;
        } catch (Exception e) {
            return List.of();
        }
    }

    @PutMapping("/{id}/publish")
    public ResponseEntity<?> publishSchedule(@PathVariable Long id, @RequestHeader("X-User-Id") String userId) {
        try {
            Schedule schedule = scheduleRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("日程不存在"));
            
            // 验证权限
            if (!schedule.getUser().getId().equals(getCurrentUserId(userId))) {
                return ResponseEntity.status(403).body(Map.of("error", "无权操作此日程"));
            }
            
            // 切换平台发布状态
            schedule.setPublished(!schedule.getPublished());
            // 如果发布到平台，同时将状态改为PUBLISHED
            if (schedule.getPublished()) {
                schedule.setStatus("PUBLISHED");
            }
            Schedule savedSchedule = scheduleRepository.save(schedule);
            
            return ResponseEntity.ok(savedSchedule);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "发布失败: " + e.getMessage()));
        }
    }
    
    @DeleteMapping("/{id}")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> deleteSchedule(@PathVariable Long id, @RequestHeader("X-User-Id") String userId) {
        try {
            Schedule schedule = scheduleRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("日程不存在"));
            
            User currentUser = userRepository.findById(getCurrentUserId(userId))
                    .orElseThrow(() -> new RuntimeException("用户不存在"));
            
            // 检查权限：必须是日程所有者或管理员
            boolean isOwner = schedule.getUser().getId().equals(currentUser.getId());
            boolean isAdmin = "ROLE_ADMIN".equals(currentUser.getRole());
            
            if (!isOwner && !isAdmin) {
                return ResponseEntity.status(403).body(Map.of("error", "无权删除此日程"));
            }
            
            // 如果是管理员删除，只取消平台发布，不删除日程数据
            if (isAdmin && !isOwner) {
                schedule.setPublished(false);
                scheduleRepository.save(schedule);
                return ResponseEntity.ok(Map.of("message", "删除成功（平台日程已取消发布）"));
            }
            
            // 如果是所有者删除，才真正删除日程
            // 先删除关联的评论
            commentRepository.deleteAll(commentRepository.findByScheduleIdOrderByCreateTimeDesc(id));
            
            // 再删除关联的点赞
            scheduleLikeRepository.deleteByScheduleId(id);
            
            // 最后删除日程
            scheduleRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "删除成功"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("error", "删除失败: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateSchedule(@PathVariable Long id, 
                                           @RequestBody Schedule updatedSchedule,
                                           @RequestHeader("X-User-Id") String userId) {
        try {
            Schedule schedule = scheduleRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("日程不存在"));

            if (!schedule.getUser().getId().equals(getCurrentUserId(userId))) {
                return ResponseEntity.status(403).body(Map.of("error", "无权修改此日程"));
            }

            if (!"DRAFT".equals(schedule.getStatus())) {
                return ResponseEntity.badRequest().body(Map.of("error", "只能修改草稿状态的日程"));
            }

            schedule.setTitle(updatedSchedule.getTitle());
            schedule.setContent(updatedSchedule.getContent());
            schedule.setStartTime(updatedSchedule.getStartTime());
            schedule.setEndTime(updatedSchedule.getEndTime());

            Schedule saved = scheduleRepository.save(schedule);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "修改失败"));
        }
    }

    @PutMapping("/{id}/edit-published")
    public ResponseEntity<?> editPublishedSchedule(@PathVariable Long id,
                                                   @RequestBody Schedule updatedSchedule,
                                                   @RequestHeader("X-User-Id") String userId) {
        try {
            Schedule schedule = scheduleRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("日程不存在"));

            if (!schedule.getUser().getId().equals(getCurrentUserId(userId))) {
                return ResponseEntity.status(403).body(Map.of("error", "无权修改此日程"));
            }

            // 允许修改已发布的日程
            schedule.setTitle(updatedSchedule.getTitle());
            schedule.setContent(updatedSchedule.getContent());
            
            // 如果提供了新的时间，也允许修改
            if (updatedSchedule.getStartTime() != null) {
                schedule.setStartTime(updatedSchedule.getStartTime());
            }
            if (updatedSchedule.getEndTime() != null) {
                schedule.setEndTime(updatedSchedule.getEndTime());
            }

            Schedule saved = scheduleRepository.save(schedule);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "修改失败"));
        }
    }

    @PostMapping("/{id}/import")
    public ResponseEntity<?> importSchedule(@PathVariable Long id, 
                                           @RequestHeader("X-User-Id") String userId) {
        try {
            Schedule originalSchedule = scheduleRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("日程不存在"));

            if (!"PUBLISHED".equals(originalSchedule.getStatus())) {
                return ResponseEntity.badRequest().body(Map.of("error", "只能导入已发布的日程"));
            }

            User currentUser = userRepository.findById(getCurrentUserId(userId))
                    .orElseThrow(() -> new RuntimeException("用户不存在"));

            Schedule newSchedule = new Schedule();
            newSchedule.setUser(currentUser);
            newSchedule.setTitle(originalSchedule.getTitle());
            newSchedule.setContent(originalSchedule.getContent());
            newSchedule.setStartTime(originalSchedule.getStartTime());
            newSchedule.setEndTime(originalSchedule.getEndTime());
            newSchedule.setStatus("DRAFT");
            newSchedule.setLikeCount(0);
            // 设置导入信息
            newSchedule.setSourceUserId(originalSchedule.getUser().getId());
            newSchedule.setOriginalScheduleId(id);
            newSchedule.setIsImported(true);

            Schedule savedSchedule = scheduleRepository.save(newSchedule);
            return ResponseEntity.ok(savedSchedule);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "导入失败"));
        }
    }

    @PostMapping("/{id}/like")
    public ResponseEntity<?> toggleLike(@PathVariable Long id, 
                                       @RequestHeader("X-User-Id") String userId) {
        try {
            Schedule schedule = scheduleRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("日程不存在"));

            Long currentUserId = getCurrentUserId(userId);
            User user = userRepository.findById(currentUserId)
                    .orElseThrow(() -> new RuntimeException("用户不存在"));

            Optional<ScheduleLike> existingLike = 
                    scheduleLikeRepository.findByScheduleIdAndUserId(id, currentUserId);

            if (existingLike.isPresent()) {
                // 取消点赞
                scheduleLikeRepository.delete(existingLike.get());
                schedule.setLikeCount(Math.max(0, schedule.getLikeCount() - 1));
                scheduleRepository.save(schedule);
                return ResponseEntity.ok(Map.of("liked", false, "likeCount", schedule.getLikeCount()));
            } else {
                // 添加点赞
                ScheduleLike like = new ScheduleLike();
                like.setSchedule(schedule);
                like.setUser(user);
                scheduleLikeRepository.save(like);
                
                schedule.setLikeCount(schedule.getLikeCount() + 1);
                scheduleRepository.save(schedule);
                return ResponseEntity.ok(Map.of("liked", true, "likeCount", schedule.getLikeCount()));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "操作失败"));
        }
    }

    @GetMapping("/{id}/liked")
    public ResponseEntity<?> checkLiked(@PathVariable Long id, 
                                       @RequestHeader("X-User-Id") String userId) {
        try {
            Long currentUserId = getCurrentUserId(userId);
            Optional<ScheduleLike> like = 
                    scheduleLikeRepository.findByScheduleIdAndUserId(id, currentUserId);
            return ResponseEntity.ok(Map.of("liked", like.isPresent()));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("liked", false));
        }
    }
}

