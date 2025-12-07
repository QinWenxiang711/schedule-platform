# 个人日程安排与分享平台

## 📋 项目简介
基于 Spring Boot 3.2.0 + Vue.js 3 + MySQL 8 的全栈日程管理与分享平台。支持日历视图、草稿管理、个人中心、发现页面等功能。

## 🚀 技术栈

### 后端
- **Java 21**
- **Spring Boot 3.2.0**
- **Spring Data JPA**
- **MySQL 8.0+**
- **Lombok**
- **Jakarta Validation**

### 前端
- **Vue.js 3.3.4**
- **Vite 4.5.14**
- **Vue Router 4**
- **Axios 1.5.0**
- **Pinia**

## ✨ 功能特性

### ✅ 用户系统
- 注册/登录（包含昵称字段）
- 头像上传与裁剪
- 昵称修改
- 密码修改
- 安全设置

### ✅ 日程管理
- 日历视图（类似 Outlook）
- 内联编辑
- 草稿箱功能
- 保存/发布日程
- 编辑已发布日程
- 删除日程

### ✅ 个人中心
- 左侧边栏菜单（1/4宽度）
  - 头像展示
  - 昵称显示
  - 新建日程
  - 草稿箱
  - 安全与隐私设置
- 右侧日程卡片（最多8个）
  - 显示年月信息
  - 日程标题和内容

### ✅ 发现页面
- 公开日程浏览
- 作者信息展示（头像+昵称+用户名）
- 作者日历预览（点击卡片查看）
- 点赞功能
- 评论功能
- 导入日程到个人日历

### ✅ 日历视图
- 月份切换
- 日程展示
- 三种保存选项：
  - 🟡 **存为草稿**：保存到草稿箱
  - 🔵 **保存**：保存为私有日程
  - 🟢 **上传平台**：发布为公开日程

## 🔧 环境要求

- **JDK 21+**：`C:\Program Files\Java\jdk-21`
- **MySQL 8.0+**：默认端口 3306
- **Node.js 16+**
- **npm 或 yarn**

## 📊 数据库配置

### 创建数据库
```sql
CREATE DATABASE schedule_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 数据库表结构
项目使用 JPA 自动建表（`spring.jpa.hibernate.ddl-auto=update`），包含以下表：
- `users`：用户表（username, password, nickname, avatar）
- `schedules`：日程表（title, content, start_time, end_time, is_published, user_id）
- `comments`：评论表（content, schedule_id, user_id, created_at）
- `schedule_likes`：点赞表（schedule_id, user_id）

### 配置文件
编辑 `backend/src/main/resources/application.properties`：
```properties
spring.application.name=schedule-platform

# 数据库配置
spring.datasource.url=jdbc:mysql://localhost:3306/schedule_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=你的数据库密码
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA配置
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect
spring.jpa.properties.hibernate.format_sql=true

# 服务器配置
server.port=8080
```

## 🎯 快速启动

### 方式一：开发模式（推荐）

#### 1. 启动后端
```powershell
cd C:\Users\16917\Desktop\machine\schedule-platform\backend
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
& "$env:JAVA_HOME\bin\java.exe" -jar target\schedule-platform-0.0.1-SNAPSHOT.jar
```

后端将在 **http://localhost:8080** 启动

#### 2. 启动前端
```powershell
cd C:\Users\16917\Desktop\machine\schedule-platform\frontend
npm run dev
```

前端将在 **http://localhost:5173** 启动

### 方式二：编译运行

#### 后端编译
```powershell
cd backend
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
./mvnw clean package -DskipTests
```

生成文件：`target/schedule-platform-0.0.1-SNAPSHOT.jar`

#### 前端编译
```powershell
cd frontend
npm install
npm run build
```

生成文件：`dist/` 目录

## 📡 API 端点

### 用户相关
- `POST /api/user/register` - 注册
- `POST /api/user/login` - 登录
- `GET /api/user/{id}` - 获取用户信息
- `PUT /api/user/{id}/nickname` - 修改昵称
- `PUT /api/user/{id}/password` - 修改密码
- `PUT /api/user/{id}/avatar` - 更新头像

### 日程相关
- `POST /api/schedule` - 创建日程
- `GET /api/schedule/user/{userId}` - 获取用户所有日程
- `GET /api/schedule/public` - 获取公开日程
- `PUT /api/schedule/{id}` - 更新日程
- `PUT /api/schedule/{id}/edit-published` - 编辑已发布日程
- `DELETE /api/schedule/{id}` - 删除日程
- `POST /api/schedule/{id}/like` - 点赞/取消点赞
- `GET /api/schedule/{id}/liked` - 检查点赞状态
- `POST /api/schedule/{id}/import` - 导入日程

### 评论相关
- `POST /api/comment` - 创建评论
- `GET /api/comment/schedule/{scheduleId}` - 获取日程评论
- `PUT /api/comment/{id}` - 更新评论
- `DELETE /api/comment/{id}` - 删除评论

## 📖 使用指南

### 1. 注册/登录
- 访问 http://localhost:5173
- 填写用户名、密码、昵称完成注册
- 使用用户名和密码登录

### 2. 个人中心
登录后自动跳转到个人中心（`/profile`）：
- 点击头像可上传新头像（支持裁剪）
- 左侧菜单：
  - **个人信息**：查看昵称和头像
  - **新建日程**：跳转到日历视图
  - **草稿箱**：查看未发布的草稿
  - **安全与隐私**：修改昵称和密码
- 右侧：显示最近8个日程卡片

### 3. 日历视图
点击"新建日程"或导航栏"日历视图"：
- 选择日期和时间
- 填写标题和内容
- 三种保存选项：
  - **存为草稿**（黄色按钮）：保存到草稿箱
  - **保存**（蓝色按钮）：保存为私有日程
  - **上传平台**（绿色按钮）：发布为公开日程

### 4. 发现页面
点击导航栏"发现精彩日程"：
- 浏览其他用户发布的公开日程
- 点击卡片查看作者完整日历视图
- 点赞、评论、导入日程到自己的日历

### 5. 头像上传
- 在个人中心点击头像
- 选择图片文件
- 使用裁剪工具调整
- 确认上传（Base64 存储）

### 6. 安全设置
- 点击左侧菜单"安全与隐私"
- 修改昵称
- 修改密码
- 保存更改

## ❓ 常见问题

### 1. 后端无法启动
- 检查 MySQL 是否运行
- 验证数据库用户名和密码
- 确认 JDK 版本为 21+

### 2. 前端编译错误
- 删除 `node_modules` 和 `package-lock.json`
- 重新运行 `npm install`
- 清除 Vite 缓存：`rm -rf node_modules/.vite`

### 3. CORS 跨域问题
后端已配置 CORS，允许 `http://localhost:5173` 访问

### 4. 数据库连接失败
检查 `application.properties` 中的数据库配置：
- URL：`jdbc:mysql://localhost:3306/schedule_db`
- 用户名：`root`
- 密码：修改为实际密码

## 📂 项目结构

```
schedule-platform/
├── backend/                    # Spring Boot 后端
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/example/schedule/
│   │   │   │       ├── controller/     # REST API 控制器
│   │   │   │       ├── entity/         # JPA 实体
│   │   │   │       ├── repository/     # JPA 仓库
│   │   │   │       └── ScheduleApplication.java
│   │   │   └── resources/
│   │   │       └── application.properties
│   └── pom.xml
│
└── frontend/                   # Vue.js 前端
    ├── src/
    │   ├── views/             # 页面组件
    │   │   ├── Login.vue
    │   │   ├── Profile.vue
    │   │   ├── CalendarView.vue
    │   │   └── DiscoverSchedules.vue
    │   ├── main.js
    │   └── style.css
    ├── package.json
    └── vite.config.js
```

## 👨‍💻 开发团队
- GitHub Copilot

## 📄 许可证
MIT License

## 📝 更新日志

### v1.0.0 (2025-12-06)
- ✅ 完整的用户系统（注册/登录/昵称/头像）
- ✅ 日历视图与内联编辑
- ✅ 草稿箱功能
- ✅ 个人中心重构
- ✅ 发现页面（作者日历预览）
- ✅ 评论与点赞系统
- ✅ 日程导入功能
- ✅ 头像上传与裁剪
- ✅ 安全设置（昵称/密码修改）

## 🎯 未来计划
- 🔲 日程提醒功能
- 🔲 日程分类标签
- 🔲 搜索与筛选
- 🔲 用户关注系统
- 🔲 移动端适配
- 🔲 国际化支持

---

**访问地址**：http://localhost:5173  
**后端API**：http://localhost:8080
