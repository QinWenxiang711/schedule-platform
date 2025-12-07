package com.example.schedule.controller;

import com.example.schedule.entity.Comment;
import com.example.schedule.entity.Schedule;
import com.example.schedule.entity.User;
import com.example.schedule.repository.CommentRepository;
import com.example.schedule.repository.ScheduleRepository;
import com.example.schedule.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comment")
@CrossOrigin(origins = "*")
public class CommentController {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private UserRepository userRepository;

    private Long getCurrentUserId(String userIdHeader) {
        return Long.parseLong(userIdHeader);
    }

    @PostMapping
    public ResponseEntity<?> createComment(@RequestBody Map<String, Object> commentData, 
                                          @RequestHeader("X-User-Id") String userId) {
        try {
            if (commentData.get("scheduleId") == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "日程ID不能为空"));
            }
            
            if (commentData.get("content") == null || commentData.get("content").toString().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "评论内容不能为空"));
            }
            
            Long scheduleId = Long.parseLong(commentData.get("scheduleId").toString());
            String content = commentData.get("content").toString().trim();

            Schedule schedule = scheduleRepository.findById(scheduleId)
                    .orElseThrow(() -> new RuntimeException("日程不存在"));

            if (!"PUBLISHED".equals(schedule.getStatus())) {
                return ResponseEntity.badRequest().body(Map.of("error", "只能评论已发布的日程"));
            }

            User user = userRepository.findById(getCurrentUserId(userId))
                    .orElseThrow(() -> new RuntimeException("用户不存在"));

            Comment comment = new Comment();
            comment.setSchedule(schedule);
            comment.setUser(user);
            comment.setContent(content);

            Comment savedComment = commentRepository.save(comment);
            return ResponseEntity.ok(savedComment);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of("error", "评论失败: " + e.getMessage()));
        }
    }

    @GetMapping("/schedule/{scheduleId}")
    public List<Comment> getComments(@PathVariable Long scheduleId) {
        return commentRepository.findByScheduleIdOrderByCreateTimeDesc(scheduleId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteComment(@PathVariable Long id, 
                                          @RequestHeader("X-User-Id") String userId,
                                          @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        try {
            Comment comment = commentRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("评论不存在"));

            Long currentUserId = getCurrentUserId(userId);
            
            // 只有评论作者或管理员可以删除
            if (!comment.getUser().getId().equals(currentUserId) && 
                !"ROLE_ADMIN".equals(userRole)) {
                return ResponseEntity.status(403).body(Map.of("error", "无权删除此评论"));
            }

            commentRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "删除成功"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "删除失败"));
        }
    }
}
