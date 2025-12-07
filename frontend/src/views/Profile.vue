<template>
  <div class="profile-container">
    <!-- Header 导航栏 -->
    <header class="header">
      <div class="header-left">
        <img :src="currentUser.avatar || 'data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' width=\'100\' height=\'100\'%3E%3Ccircle cx=\'50\' cy=\'50\' r=\'50\' fill=\'%23cccccc\'/%3E%3C/svg%3E'" alt="头像" class="header-avatar">
        <h1 class="title">个人中心</h1>
      </div>
      <div class="header-actions">
        <button @click="router.push('/discover')" class="nav-btn">🌟 发现日程</button>
        <button v-if="currentUser.role === 'ROLE_ADMIN'" @click="router.push('/admin')" class="nav-btn admin-btn">🛡️ 管理</button>
        <button @click="logout" class="nav-btn logout-btn">🚪 退出登录</button>
      </div>
    </header>

    <!-- 左侧菜单栏 -->
    <div class="sidebar">
      <div class="user-info">
        <div class="avatar-wrapper" @click="showAvatarUpload = true">
          <img :src="currentUser.avatar" alt="头像" class="avatar">
          <div class="avatar-overlay">
            <span>更换头像</span>
          </div>
        </div>
        <h3 class="nickname">{{ currentUser.nickname || currentUser.username }}</h3>
      </div>

      <nav class="menu">
        <div class="menu-item" @click="showNewScheduleCalendar">
          <i class="icon">📝</i>
          <span>新建日程</span>
        </div>
        <div class="menu-item" @click="showDraftBoxModal = true">
          <i class="icon">📦</i>
          <span>草稿箱</span>
          <span v-if="drafts.length > 0" class="badge">{{ drafts.length }}</span>
        </div>
        <div class="menu-item" @click="showSecurityModal = true">
          <i class="icon">🔒</i>
          <span>账号安全隐私</span>
        </div>
      </nav>
    </div>

    <!-- 右侧日程缩略窗口 -->
    <div class="schedules-grid">
      <!-- 空状态提示卡片 - 始终显示在第一个位置 -->
      <div v-if="mySchedules.length === 0" class="empty-prompt-card" @click="showNewScheduleCalendar">
        <div class="prompt-icon">✨</div>
        <h3>请开始你的日程管理吧!</h3>
        <p>点击创建你的第一个日程</p>
      </div>

      <div 
        v-for="schedule in mySchedules" 
        :key="schedule.id"
        class="schedule-card"
        :class="{ 'imported-card': schedule.isImported }"
        @click="viewScheduleCalendar(schedule)"
      >
        <!-- 导入标记 -->
        <div v-if="schedule.isImported" class="imported-badge">
          📥 导入的日程
        </div>
        
        <div class="card-header">
          <h3>{{ schedule.title }}</h3>
          <span class="date-badge">{{ formatMonthYear(schedule.startTime) }}</span>
        </div>
        
        <!-- 导入来源信息 -->
        <div v-if="schedule.isImported && schedule.sourceUser" class="imported-source">
          <img :src="schedule.sourceUser.avatar" :alt="schedule.sourceUser.username" class="source-avatar">
          <div class="source-info">
            <span class="source-username">{{ schedule.sourceUser.username }}</span>
            <span class="source-label">原作者</span>
          </div>
        </div>
        
        <div class="card-content">
          <p class="content-preview">{{ schedule.content }}</p>
          <div class="time-info">
            <span>📅 {{ formatDate(schedule.startTime) }}</span>
          </div>
        </div>
        <div class="card-footer">
          <span class="status" :class="schedule.published ? 'public' : 'draft'">
            {{ schedule.published ? '已发布' : '未发布' }}
          </span>
          <div class="actions">
            <button @click.stop="editSchedule(schedule)" class="action-btn">编辑</button>
            <button @click.stop="deleteSchedule(schedule.id)" class="action-btn delete">删除</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 账号安全隐私弹窗 -->
    <div v-if="showSecurityModal" class="modal-overlay" @click="showSecurityModal = false">
      <div class="modal-content security-modal" @click.stop>
        <div class="modal-header">
          <h3>账号安全隐私</h3>
          <button class="close-btn" @click="showSecurityModal = false">✕</button>
        </div>
        <div class="modal-body">
          <div class="form-group">
            <label>昵称</label>
            <div class="input-with-action">
              <input 
                v-model="editingNickname" 
                :disabled="!isEditingNickname"
                class="form-input"
              >
              <button 
                @click="toggleNicknameEdit" 
                class="edit-toggle-btn"
              >
                {{ isEditingNickname ? '保存' : '修改' }}
              </button>
            </div>
          </div>

          <div class="form-group">
            <label>用户名</label>
            <input 
              :value="currentUser.username" 
              disabled 
              class="form-input"
            >
          </div>

          <div class="form-group">
            <label>密码</label>
            <div class="password-group">
              <input 
                v-if="isEditingPassword"
                v-model="passwordData.oldPassword"
                type="password"
                placeholder="原密码"
                class="form-input"
              >
              <input 
                v-if="isEditingPassword"
                v-model="passwordData.newPassword"
                type="password"
                placeholder="新密码"
                class="form-input"
              >
              <div v-else class="password-display">
                <input 
                  :type="showPassword ? 'text' : 'password'"
                  value="********"
                  disabled
                  class="form-input"
                >
                <button @click="showPassword = !showPassword" class="eye-btn">
                  {{ showPassword ? '👁️' : '👁️‍🗨️' }}
                </button>
              </div>
              <button 
                @click="togglePasswordEdit" 
                class="edit-toggle-btn"
              >
                {{ isEditingPassword ? '保存' : '修改' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 头像上传裁切弹窗 -->
    <div v-if="showAvatarUpload" class="modal-overlay" @click="showAvatarUpload = false">
      <div class="modal-content avatar-modal" @click.stop>
        <div class="modal-header">
          <h3>上传头像</h3>
          <button class="close-btn" @click="showAvatarUpload = false">✕</button>
        </div>
        <div class="modal-body">
          <div class="upload-hint">
            <span class="hint-text">💡 支持 JPG、PNG 格式，文件大小不超过 2MB</span>
          </div>
          <input 
            type="file" 
            ref="avatarInput"
            accept="image/*"
            @change="handleAvatarSelect"
            style="display: none"
          >
          <div v-if="!selectedImage" class="upload-area" @click="$refs.avatarInput.click()">
            <div class="upload-icon">📷</div>
            <p>点击选择图片</p>
          </div>
          <div v-else class="crop-area">
            <img :src="selectedImage" ref="cropImage" class="crop-image">
            <div class="crop-actions">
              <button @click="confirmAvatar" class="confirm-btn">确认上传</button>
              <button @click="cancelAvatar" class="cancel-btn">取消</button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 草稿箱弹窗 -->
    <div v-if="showDraftBoxModal" class="modal-overlay" @click="showDraftBoxModal = false">
      <div class="modal-content draft-modal" @click.stop>
        <div class="modal-header">
          <h3>草稿箱</h3>
          <button class="close-btn" @click="showDraftBoxModal = false">✕</button>
        </div>
        <div class="modal-body">
          <div v-if="drafts.length === 0" class="empty-drafts">
            <p>暂无草稿</p>
          </div>
          <div v-else class="drafts-list">
            <div v-for="draft in drafts" :key="draft.id" class="draft-item">
              <div class="draft-info">
                <h4>{{ draft.title || '未命名' }}</h4>
                <p>{{ draft.content?.substring(0, 50) }}...</p>
                <span class="draft-time">{{ formatDate(draft.savedAt) }}</span>
              </div>
              <div class="draft-actions">
                <button @click="loadDraftAndEdit(draft)" class="load-btn">编辑</button>
                <button @click="deleteDraft(draft.id)" class="delete-btn">删除</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import axios from 'axios'

const router = useRouter()
const route = useRoute()

const currentUser = ref({
  id: null,
  username: '',
  nickname: '',
  avatar: ''
})

const mySchedules = ref([])
const drafts = ref([])

const showSecurityModal = ref(false)
const showAvatarUpload = ref(false)
const showDraftBoxModal = ref(false)

const editingNickname = ref('')
const isEditingNickname = ref(false)

const showPassword = ref(false)
const isEditingPassword = ref(false)
const passwordData = ref({
  oldPassword: '',
  newPassword: ''
})

const selectedImage = ref(null)
const avatarInput = ref(null)

// 加载用户信息
const logout = () => {
  localStorage.removeItem('user')
  router.push('/')
}

const loadUserInfo = async () => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    const user = JSON.parse(userStr)
    currentUser.value = user
    editingNickname.value = user.nickname || user.username
    
    // 设置默认头像
    if (!currentUser.value.avatar) {
      currentUser.value.avatar = 'data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' width=\'100\' height=\'100\'%3E%3Ccircle cx=\'50\' cy=\'50\' r=\'50\' fill=\'%23cccccc\'/%3E%3C/svg%3E'
    }
    
    // 从服务器获取最新信息
    try {
      const response = await axios.get(`http://localhost:8080/api/user/${user.id}`)
      currentUser.value = response.data
      if (!currentUser.value.avatar) {
        currentUser.value.avatar = 'data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' width=\'100\' height=\'100\'%3E%3Ccircle cx=\'50\' cy=\'50\' r=\'50\' fill=\'%23cccccc\'/%3E%3C/svg%3E'
      }
      localStorage.setItem('user', JSON.stringify(currentUser.value))
    } catch (error) {
      console.error('获取用户信息失败:', error)
    }
  }
}

// 加载我的日程
const loadMySchedules = async () => {
  try {
    const response = await axios.get('http://localhost:8080/api/schedule/my', {
      headers: {
        'X-User-Id': currentUser.value.id
      }
    })
    
    // 处理导入的日程，获取原作者信息
    const allSchedules = response.data || []
    const schedules = allSchedules.slice(0, 8)
    
    // 深拷贝日程对象，防止引用污染
    const processedSchedules = schedules.map(schedule => ({
      ...schedule,
      sourceUser: null
    }))
    
    for (let i = 0; i < processedSchedules.length; i++) {
      const schedule = processedSchedules[i]
      // 如果是导入的日程且有原作者ID，获取作者信息
      if (schedule.isImported && schedule.sourceUserId) {
        try {
          const userResponse = await axios.get(
            `http://localhost:8080/api/user/${schedule.sourceUserId}`,
            { headers: { 'X-User-Id': currentUser.value.id } }
          )
          // 添加原作者信息到日程对象（深拷贝）
          processedSchedules[i] = {
            ...schedule,
            sourceUser: userResponse.data
          }
        } catch (error) {
          console.error('获取原作者信息失败:', error)
        }
      }
    }
    
    mySchedules.value = processedSchedules
  } catch (error) {
    console.error('加载日程失败:', error)
  }
}

// 加载草稿
const loadDrafts = () => {
  const userId = currentUser.value.id
  const key = `schedule_drafts_${userId}`
  const saved = localStorage.getItem(key)
  if (saved) {
    drafts.value = JSON.parse(saved)
  }
}

// 删除草稿
const deleteDraft = (draftId) => {
  drafts.value = drafts.value.filter(d => d.id !== draftId)
  const userId = currentUser.value.id
  localStorage.setItem(`schedule_drafts_${userId}`, JSON.stringify(drafts.value))
}

// 加载草稿并编辑
const loadDraftAndEdit = (draft) => {
  router.push({
    name: 'Calendar',
    query: { draft: JSON.stringify(draft) }
  })
}

// 显示新建日程日历
const showNewScheduleCalendar = () => {
  router.push({ name: 'Calendar' })
}

// 查看日程日历视图
const viewScheduleCalendar = (schedule) => {
  router.push({
    name: 'Calendar',
    query: { scheduleId: schedule.id }
  })
}

// 编辑日程
const editSchedule = (schedule) => {
  router.push({
    name: 'Calendar',
    query: { edit: schedule.id }
  })
}

// 删除日程
const deleteSchedule = async (id) => {
  if (!confirm('确定要删除这个日程吗？')) return
  
  try {
    await axios.delete(`http://localhost:8080/api/schedule/${id}`, {
      headers: {
        'X-User-Id': currentUser.value.id
      }
    })
    await loadMySchedules()
  } catch (error) {
    console.error('删除失败:', error)
    alert('删除失败')
  }
}

// 切换昵称编辑
const toggleNicknameEdit = async () => {
  if (isEditingNickname.value) {
    // 保存
    try {
      const response = await axios.put(
        `http://localhost:8080/api/user/${currentUser.value.id}/nickname`,
        { nickname: editingNickname.value },
        {
          headers: {
            'X-User-Id': currentUser.value.id
          }
        }
      )
      currentUser.value.nickname = response.data.nickname
      currentUser.value.avatar = response.data.avatar || currentUser.value.avatar
      localStorage.setItem('user', JSON.stringify(currentUser.value))
      alert('昵称修改成功')
      await loadUserInfo()
    } catch (error) {
      console.error('修改昵称失败:', error)
      alert('修改失败')
    }
  }
  isEditingNickname.value = !isEditingNickname.value
}

// 切换密码编辑
const togglePasswordEdit = async () => {
  if (isEditingPassword.value) {
    // 保存
    if (!passwordData.value.oldPassword || !passwordData.value.newPassword) {
      alert('请填写完整信息')
      return
    }
    
    try {
      await axios.put(
        `http://localhost:8080/api/user/${currentUser.value.id}/password`,
        passwordData.value,
        {
          headers: {
            'X-User-Id': currentUser.value.id
          }
        }
      )
      alert('密码修改成功')
      passwordData.value = { oldPassword: '', newPassword: '' }
    } catch (error) {
      console.error('修改密码失败:', error)
      alert(error.response?.data?.error || '修改失败')
    }
  }
  isEditingPassword.value = !isEditingPassword.value
}

// 处理头像选择
const handleAvatarSelect = (event) => {
  const file = event.target.files[0]
  if (file) {
    // 检查文件大小 (2MB)
    if (file.size > 2 * 1024 * 1024) {
      alert('图片大小不能超过2MB，请选择更小的图片')
      event.target.value = ''
      return
    }
    const reader = new FileReader()
    reader.onload = (e) => {
      selectedImage.value = e.target.result
    }
    reader.readAsDataURL(file)
  }
}

// 确认上传头像
const confirmAvatar = async () => {
  if (!selectedImage.value) {
    alert('请先选择图片')
    return
  }
  try {
    const response = await axios.put(
      `http://localhost:8080/api/user/${currentUser.value.id}/avatar`,
      { avatar: selectedImage.value },
      {
        headers: {
          'X-User-Id': currentUser.value.id
        }
      }
    )
    currentUser.value.avatar = selectedImage.value
    localStorage.setItem('user', JSON.stringify(currentUser.value))
    showAvatarUpload.value = false
    selectedImage.value = null
    alert('头像上传成功')
    await loadUserInfo()
  } catch (error) {
    console.error('上传头像失败:', error)
    console.error('错误详情:', error.response?.data)
    alert(error.response?.data?.error || '上传失败，请重试')
  }
}

// 取消上传
const cancelAvatar = () => {
  selectedImage.value = null
  showAvatarUpload.value = false
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

const formatMonthYear = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return `${date.getFullYear()}年${date.getMonth() + 1}月`
}

onMounted(() => {
  loadUserInfo()
  loadMySchedules()
  loadDrafts()
  
  // 检查是否需要刷新（从Calendar返回时）
  if (sessionStorage.getItem('refreshProfile')) {
    sessionStorage.removeItem('refreshProfile')
    // 延迟刷新确保后端数据已提交
    setTimeout(() => {
      loadMySchedules()
    }, 200)
  }
})

// 监听路由变化，当路由路径变化时刷新日程
watch(() => route, () => {
  if (route.path === '/profile' && currentUser.value.id) {
    const needsRefresh = sessionStorage.getItem('refreshProfile')
    if (needsRefresh) {
      sessionStorage.removeItem('refreshProfile')
      setTimeout(() => {
        loadMySchedules()
      }, 200)
    }
  }
})
</script>

<style scoped>
.profile-container {
  min-height: 100vh;
  background: url('/tokyo-bg.jpg') center/cover no-repeat fixed;
  display: flex;
  flex-direction: column;
  position: relative;
}

.profile-container::before {
  content: '';
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  width: 100vw;
  height: 100vh;
  background: rgba(0, 0, 0, 0.3);
  z-index: 0;
}

.profile-container > * {
  position: relative;
  z-index: 1;
}

/* Header 导航栏 */
.header {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  padding: 15px 40px;
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: relative;
  z-index: 100;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.3);
  margin: 20px 20px 20px 20px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 15px;
}

.header-avatar {
  width: 45px;
  height: 45px;
  border-radius: 50%;
  border: 2px solid #667eea;
  object-fit: cover;
}

.title {
  color: #667eea;
  margin: 0;
  font-size: 1.5rem;
  font-weight: 600;
}

.header-actions {
  display: flex;
  gap: 15px;
}

.nav-btn {
  padding: 10px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 500;
  transition: all 0.3s ease;
  font-size: 14px;
}

.nav-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.logout-btn {
  background: linear-gradient(135deg, #ff6b6b 0%, #ff8e53 100%);
}

.admin-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

/* 主内容区 */
.profile-container > .sidebar,
.profile-container > .schedules-grid {
  flex-shrink: 0;
}

/* 左侧菜单栏 */
.sidebar {
  width: 280px;
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  padding: 30px 20px;
  box-shadow: 2px 0 15px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  position: absolute;
  left: 20px;
  top: 120px;
  bottom: 20px;
  overflow-y: auto;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.user-info {
  text-align: center;
  margin-bottom: 35px;
  padding-bottom: 25px;
  border-bottom: 2px solid rgba(102, 126, 234, 0.2);
}

.avatar-wrapper {
  position: relative;
  width: 100px;
  height: 100px;
  margin: 0 auto 15px;
  cursor: pointer;
  border-radius: 50%;
  overflow: hidden;
  border: 3px solid #667eea;
}

.avatar {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s;
}

.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}

.avatar-overlay span {
  color: white;
  font-size: 12px;
}

.nickname {
  color: #667eea;
  font-size: 18px;
  margin: 10px 0 0 0;
  font-weight: 600;
}

.menu {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-radius: 15px;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
  box-shadow: 0 3px 10px rgba(102, 126, 234, 0.25);
}

.menu-item:hover {
  transform: translateX(5px);
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
}

.menu-item .icon {
  font-size: 20px;
}

.badge {
  position: absolute;
  right: 15px;
  background: #ff6b6b;
  color: white;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 12px;
}

/* 右侧日程网格 */
.schedules-grid {
  margin-left: 340px;
  margin-top: 0;
  padding: 0 30px 30px 30px;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 25px;
  align-content: start;
}

.schedule-card {
  background: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(15px);
  -webkit-backdrop-filter: blur(15px);
  border-radius: 18px;
  padding: 24px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 5px 20px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  display: flex;
  flex-direction: column;
  height: 100%;
}

.schedule-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 35px rgba(102, 126, 234, 0.25);
  border: 1px solid rgba(255, 255, 255, 0.5);
}

/* 导入日程卡片特殊样式 */
.schedule-card.imported-card {
  border: 2px solid rgba(102, 126, 234, 0.4);
  position: relative;
}

.imported-badge {
  position: absolute;
  top: -14px;
  left: 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 5px 14px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 700;
  box-shadow: 0 3px 10px rgba(102, 126, 234, 0.35);
  letter-spacing: 0.3px;
}

.imported-source {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 12px 0 15px 0;
  padding: 10px;
  background: rgba(102, 126, 234, 0.1);
  border-radius: 10px;
  border-left: 3px solid #667eea;
}

.source-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid #667eea;
}

.source-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.source-username {
  font-weight: 600;
  color: #333;
  font-size: 14px;
}

.source-label {
  font-size: 12px;
  color: #667eea;
  font-weight: 500;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
  gap: 12px;
}

.card-header h3 {
  margin: 0;
  color: #2d3436;
  font-size: 17px;
  font-weight: 700;
  flex: 1;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.date-badge {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 5px 14px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.25);
}

.card-content {
  flex: 1;
  margin-bottom: 14px;
}

.content-preview {
  color: #636e72;
  font-size: 13px;
  margin: 0 0 8px 0;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 1.6;
}

.time-info {
  color: #95a5a6;
  font-size: 12px;
  font-weight: 500;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 14px;
  border-top: 2px solid rgba(255, 255, 255, 0.3);
  gap: 10px;
}

.status {
  padding: 5px 12px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
  flex-shrink: 0;
}

.status.public {
  background: #e8f5e9;
  color: #4caf50;
}

.status.draft {
  background: #fff3e0;
  color: #ff9800;
}

.actions {
  display: flex;
  gap: 6px;
}

.action-btn {
  padding: 7px 14px;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 12px;
  transition: all 0.3s ease;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  font-weight: 600;
  flex: 1;
  white-space: nowrap;
}

.action-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.3);
}

.action-btn.delete {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

/* 空状态提示卡片 */
.empty-prompt-card {
  background: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(15px);
  -webkit-backdrop-filter: blur(15px);
  border-radius: 18px;
  padding: 40px 30px;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 5px 20px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  border: 2px dashed rgba(255, 255, 255, 0.4);
  text-align: center;
  min-height: 200px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.empty-prompt-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 30px rgba(102, 126, 234, 0.25);
  border-color: rgba(102, 126, 234, 0.5);
}

.prompt-icon {
  font-size: 60px;
  margin-bottom: 20px;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.1); }
}

.empty-prompt-card h3 {
  color: #667eea;
  font-size: 22px;
  margin: 0 0 10px 0;
  font-weight: 600;
}

.empty-prompt-card p {
  color: #999;
  font-size: 15px;
  margin: 0;
}

/* 旧的空状态样式保留以防万一 */
.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 60px 20px;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 15px;
}

.empty-icon {
  font-size: 80px;
  margin-bottom: 20px;
}

.empty-state p {
  color: #666;
  font-size: 18px;
  margin-bottom: 20px;
}

.create-btn {
  padding: 12px 30px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 25px;
  font-size: 16px;
  cursor: pointer;
  transition: all 0.3s;
}

.create-btn:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
}

/* 弹窗样式 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  border-radius: 15px;
  padding: 0;
  max-width: 500px;
  width: 90%;
  max-height: 80vh;
  overflow-y: auto;
  border: 1px solid rgba(255, 255, 255, 0.3);
  box-shadow: 0 20px 60px rgba(102, 126, 234, 0.2), inset 0 1px 1px rgba(255, 255, 255, 0.2);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  border-bottom: 1px solid #f0f0f0;
}

.modal-header h3 {
  margin: 0;
  color: #333;
}

.close-btn {
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
  color: #999;
  padding: 0;
  width: 30px;
  height: 30px;
}

.modal-body {
  padding: 20px;
}

/* 表单样式 */
.form-group {
  margin-bottom: 20px;
}

.form-group label {
  display: block;
  margin-bottom: 8px;
  color: #333;
  font-weight: 500;
}

.form-input {
  width: 100%;
  padding: 10px;
  border: 1px solid #ddd;
  border-radius: 8px;
  font-size: 14px;
}

.form-input:disabled {
  background: #f5f5f5;
  cursor: not-allowed;
}

.input-with-action {
  display: flex;
  gap: 10px;
}

.edit-toggle-btn {
  padding: 10px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  white-space: nowrap;
}

.password-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.password-display {
  display: flex;
  gap: 10px;
  align-items: center;
}

.eye-btn {
  background: #f0f0f0;
  border: none;
  padding: 10px;
  border-radius: 8px;
  cursor: pointer;
}

/* 头像上传 */
.upload-hint {
  background: linear-gradient(135deg, #e3f2fd 0%, #f3e5f5 100%);
  padding: 12px 16px;
  border-radius: 10px;
  margin-bottom: 20px;
  border-left: 4px solid #667eea;
}

.hint-text {
  color: #667eea;
  font-size: 14px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 8px;
}

.upload-area {
  border: 2px dashed #ddd;
  border-radius: 10px;
  padding: 60px 20px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s;
}

.upload-area:hover {
  border-color: #667eea;
  background: #f9f9f9;
}

.upload-icon {
  font-size: 60px;
  margin-bottom: 15px;
}

.crop-area {
  text-align: center;
}

.crop-image {
  max-width: 100%;
  max-height: 400px;
  border-radius: 10px;
  margin-bottom: 20px;
}

.crop-actions {
  display: flex;
  gap: 10px;
  justify-content: center;
}

.confirm-btn, .cancel-btn {
  padding: 10px 30px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
}

.confirm-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.cancel-btn {
  background: #f0f0f0;
  color: #666;
}

/* 草稿列表 */
.empty-drafts {
  text-align: center;
  padding: 40px;
  color: #999;
}

.drafts-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.draft-item {
  background: #f9f9f9;
  border-radius: 10px;
  padding: 15px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.draft-info h4 {
  margin: 0 0 5px 0;
  color: #333;
  font-size: 16px;
}

.draft-info p {
  margin: 0 0 5px 0;
  color: #666;
  font-size: 13px;
}

.draft-time {
  color: #999;
  font-size: 12px;
}

.draft-actions {
  display: flex;
  gap: 8px;
}

.load-btn, .delete-btn {
  padding: 6px 15px;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
}

.load-btn {
  background: #667eea;
  color: white;
}

.delete-btn {
  background: #ff6b6b;
  color: white;
}
</style>
