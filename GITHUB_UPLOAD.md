# 上传项目到 GitHub

## 步骤 1：在 GitHub 创建新仓库

1. 访问 https://github.com/new
2. 填写仓库信息：
   - **Repository name**：`schedule-platform`（或你想要的名字）
   - **Description**：`A Vue3 + Spring Boot schedule management platform with calendar and discovery features`
   - **Public/Private**：选择 Public（公开）或 Private（私密）
   - **不要勾选**"Add a README file"（我们已有）
   - **不要勾选**"Add .gitignore file"（我们已有）
   - **不要勾选**"Add a license"（可选）

3. 点击 **Create repository** 按钮
4. GitHub 会给你一个远程仓库 URL，形如：`https://github.com/你的用户名/schedule-platform.git`

---

## 步骤 2：在本地添加远程仓库（在 PowerShell 中执行）

```powershell
cd c:\Users\16917\Desktop\machine\schedule-platform

# 替换 YOUR_USERNAME 为你的 GitHub 用户名
git remote add origin https://github.com/YOUR_USERNAME/schedule-platform.git

# 验证远程仓库已添加
git remote -v
```

---

## 步骤 3：推送代码到 GitHub

```powershell
# 重命名主分支为 main（GitHub 默认）
git branch -M main

# 推送代码到 GitHub
git push -u origin main
```

如果是第一次推送到 GitHub，会弹出认证窗口。

---

## 其他常用命令

### 使用 GitHub 个人访问令牌（推荐）

1. 生成令牌：https://github.com/settings/tokens
   - 选择 **Generate new token (classic)**
   - 勾选 `repo` 权限
   - 复制生成的令牌

2. 在 PowerShell 中设置凭证：
```powershell
# Windows 会弹出凭证管理器
git push -u origin main
# 当提示用户名时，输入 GitHub 用户名
# 当提示密码时，粘贴你的 Personal Access Token
```

### 后续更新上传

```powershell
cd c:\Users\16917\Desktop\machine\schedule-platform

# 查看改动
git status

# 提交更改
git add .
git commit -m "你的提交信息"

# 推送到 GitHub
git push origin main
```

---

## 检查清单

✅ Git 仓库已初始化  
✅ .gitignore 已配置（忽略 dist/, node_modules/, target/ 等）  
✅ README.md 已创建  
✅ 127 个文件已提交到本地仓库  

等待你：
- [ ] 在 GitHub 创建新仓库
- [ ] 替换 YOUR_USERNAME 并执行推送命令
- [ ] 验证代码已成功推送到 GitHub

---

## 常见问题

**Q：推送失败，显示"Authentication failed"**  
A：使用个人访问令牌而不是密码。参考上面的令牌生成步骤。

**Q：想删除远程仓库的关联**  
A：`git remote remove origin`

**Q：想修改远程 URL**  
A：`git remote set-url origin 新的URL`

**Q：想查看本地和远程的区别**  
A：`git log origin/main --oneline`
