package com.example.schedule.controller;

import com.example.schedule.entity.User;
import com.example.schedule.entity.Schedule;
import com.example.schedule.repository.UserRepository;
import com.example.schedule.repository.ScheduleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/user")
@CrossOrigin(origins = "*")
public class UserController {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ScheduleRepository scheduleRepository;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {
        // Check if username already exists
        Optional<User> existingUser = userRepository.findByUsername(user.getUsername());
        if (existingUser.isPresent()) {
            return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "该用户名已被使用"));
        }
        
        // Set default role and nickname
        user.setRole("ROLE_USER");
        if (user.getNickname() == null || user.getNickname().trim().isEmpty()) {
            user.setNickname(user.getUsername()); // 默认昵称为用户名
        }
        // 默认灰色头像
        if (user.getAvatar() == null) {
            user.setAvatar("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='100' height='100'%3E%3Ccircle cx='50' cy='50' r='50' fill='%23cccccc'/%3E%3C/svg%3E");
        }
        User savedUser = userRepository.save(user);
        return ResponseEntity.ok(savedUser);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> loginData) {
        String username = loginData.get("username");
        String password = loginData.get("password");
        
        Optional<User> userOpt = userRepository.findByUsername(username);
        
        if (userOpt.isEmpty()) {
            return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "用户名或密码错误"));
        }
        
        User user = userOpt.get();
        if (!user.getPassword().equals(password)) {
            return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "用户名或密码错误"));
        }
        
        return ResponseEntity.ok(user);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isEmpty()) {
            return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "用户不存在"));
        }
        return ResponseEntity.ok(userOpt.get());
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllUsers(@RequestHeader("X-User-Id") String userId) {
        // 验证是否是管理员
        Optional<User> userOpt = userRepository.findById(Long.parseLong(userId));
        if (userOpt.isEmpty() || !userOpt.get().getRole().equals("ROLE_ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "只有管理员可以查看用户列表"));
        }
        
        return ResponseEntity.ok(userRepository.findAll());
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchUsers(@RequestParam String keyword,
                                         @RequestHeader("X-User-Id") String userId) {
        // 验证是否是管理员
        Optional<User> userOpt = userRepository.findById(Long.parseLong(userId));
        if (userOpt.isEmpty() || !userOpt.get().getRole().equals("ROLE_ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "只有管理员可以搜索用户"));
        }
        
        List<User> results = userRepository.searchByKeyword(keyword);
        return ResponseEntity.ok(results);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id,
                                        @RequestHeader("X-User-Id") String userId) {
        // 验证是否是管理员
        Optional<User> adminOpt = userRepository.findById(Long.parseLong(userId));
        if (adminOpt.isEmpty() || !adminOpt.get().getRole().equals("ROLE_ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "只有管理员可以删除用户"));
        }
        
        // 检查用户是否存在
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "用户不存在"));
        }
        
        // 防止删除管理员
        if (userOpt.get().getRole().equals("ROLE_ADMIN")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", "无法删除管理员账户"));
        }
        
        userRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "用户删除成功"));
    }

    @PutMapping("/{id}/nickname")
    public ResponseEntity<?> updateNickname(@PathVariable Long id, 
                                            @RequestBody Map<String, String> data,
                                            @RequestHeader("X-User-Id") String userId) {
        if (!id.toString().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "无权修改"));
        }
        
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "用户不存在"));
        }
        
        User user = userOpt.get();
        user.setNickname(data.get("nickname"));
        userRepository.save(user);
        return ResponseEntity.ok(user);
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<?> updatePassword(@PathVariable Long id,
                                            @RequestBody Map<String, String> data,
                                            @RequestHeader("X-User-Id") String userId) {
        if (!id.toString().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "无权修改"));
        }
        
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "用户不存在"));
        }
        
        User user = userOpt.get();
        String oldPassword = data.get("oldPassword");
        String newPassword = data.get("newPassword");
        
        if (!user.getPassword().equals(oldPassword)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "原密码错误"));
        }
        
        user.setPassword(newPassword);
        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "密码修改成功"));
    }

    @PutMapping("/{id}/avatar")
    public ResponseEntity<?> updateAvatar(@PathVariable Long id,
                                          @RequestBody Map<String, String> data,
                                          @RequestHeader("X-User-Id") String userId) {
        try {
            if (!id.toString().equals(userId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "无权修改"));
            }
            
            if (data == null || data.get("avatar") == null || data.get("avatar").isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("error", "头像数据为空"));
            }
            
            Optional<User> userOpt = userRepository.findById(id);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "用户不存在"));
            }
            
            User user = userOpt.get();
            String avatarData = data.get("avatar");
            
            user.setAvatar(avatarData);
            User savedUser = userRepository.save(user);
            
            return ResponseEntity.ok(savedUser);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "上传失败: " + e.getMessage()));
        }
    }

    @GetMapping("/{id}/published-schedules")
    public ResponseEntity<?> getUserPublishedSchedules(@PathVariable Long id, 
                                                       @RequestHeader("X-User-Id") String userId) {
        try {
            Optional<User> userOpt = userRepository.findById(id);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "用户不存在"));
            }
            
            // 获取该用户所有已发布到平台的日程
            List<Schedule> schedules = scheduleRepository.findByUserIdAndPublishedTrue(id);
            return ResponseEntity.ok(schedules);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "获取用户日程失败"));
        }
    }

    @GetMapping("/schedules")
    public ResponseEntity<?> getUserSchedules(@RequestHeader("X-User-Id") String userId) {
        try {
            Long userId_Long = Long.parseLong(userId);
            Optional<User> userOpt = userRepository.findById(userId_Long);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "用户不存在"));
            }
            
            // 获取该用户所有日程（包括已发布和未发布的）
            List<Schedule> schedules = scheduleRepository.findByUserId(userId_Long);
            return ResponseEntity.ok(schedules);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "获取用户日程失败: " + e.getMessage()));
        }
    }
}
