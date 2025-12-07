<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'

const router = useRouter()
const user = JSON.parse(localStorage.getItem('user') || '{}')

const allSchedules = ref([])
const searchKeyword = ref('')
const selectedSchedule = ref(null)
const showDetailModal = ref(false)
const activeTab = ref('schedules')

// 用户管理相关
const allUsers = ref([])
const userSearchKeyword = ref('')

// 检查是否是管理员
if (user.role !== 'ROLE_ADMIN') {
  alert('无权访问此页面')
  router.push('/profile')
}

const fetchAllPublicSchedules = async () => {
  try {
    const response = await axios.get('http://localhost:8080/api/schedule/public')
    allSchedules.value = response.data
  } catch (error) {
    console.error('获取日程失败:', error)
    alert('获取日程失败')
  }
}

const fetchAllUsers = async () => {
  try {
    const response = await axios.get('http://localhost:8080/api/user/all', {
      headers: { 'X-User-Id': user.id }
    })
    allUsers.value = response.data
  } catch (error) {
    console.error('获取用户列表失败:', error)
    alert('获取用户列表失败')
  }
}

const deleteUser = async (userId) => {
  if (userId === user.id) {
    alert('不能删除自己的账户')
    return
  }
  
  if (!confirm('确定要删除这个用户吗？此操作不可恢复！')) return
  
  try {
    await axios.delete(`http://localhost:8080/api/user/${userId}`, {
      headers: { 'X-User-Id': user.id }
    })
    alert('删除成功！')
    await fetchAllUsers()
  } catch (error) {
    console.error('删除用户失败:', error)
    alert(error.response?.data?.error || '删除失败，请重试')
  }
}

const filteredSchedules = computed(() => {
  if (!searchKeyword.value.trim()) return allSchedules.value
  
  const keyword = searchKeyword.value.toLowerCase()
  return allSchedules.value.filter(schedule => {
    const titleMatch = schedule.title?.toLowerCase().includes(keyword)
    const contentMatch = schedule.content?.toLowerCase().includes(keyword)
    const usernameMatch = schedule.user?.username?.toLowerCase().includes(keyword)
    const nicknameMatch = schedule.user?.nickname?.toLowerCase().includes(keyword)
    const dateMatch = schedule.startTime?.includes(keyword) || schedule.createTime?.includes(keyword)
    return titleMatch || contentMatch || usernameMatch || nicknameMatch || dateMatch
  })
})

const filteredUsers = computed(() => {
  if (!userSearchKeyword.value.trim()) return allUsers.value
  
  const keyword = userSearchKeyword.value.toLowerCase()
  return allUsers.value.filter(userItem => {
    const usernameMatch = userItem.username?.toLowerCase().includes(keyword)
    const nicknameMatch = userItem.nickname?.toLowerCase().includes(keyword)
    return usernameMatch || nicknameMatch
  })
})

const viewScheduleDetail = (schedule) => {
  selectedSchedule.value = schedule
  showDetailModal.value = true
}

const closeDetail = () => {
  showDetailModal.value = false
  selectedSchedule.value = null
}

const deleteSchedule = async (scheduleId) => {
  if (!confirm('确定要删除这个日程吗？此操作不可恢复！')) return
  
  try {
    await axios.delete(`http://localhost:8080/api/schedule/${scheduleId}`, {
      headers: { 'X-User-Id': user.id }
    })
    alert('删除成功！')
    await fetchAllPublicSchedules()
    closeDetail()
  } catch (error) {
    console.error('删除失败:', error)
    alert(error.response?.data?.error || '删除失败，请重试')
  }
}

const formatDateTime = (dateTime) => {
  return new Date(dateTime).toLocaleString('zh-CN')
}

const goBack = () => {
  router.push('/profile')
}

onMounted(() => {
  fetchAllPublicSchedules()
  fetchAllUsers()
})
</script>

<script>
import { computed } from 'vue'
export default {
  name: 'AdminPanel'
}
</script>

<template>
  <div class="admin-container">
    <header class="admin-header">
      <div class="header-left">
        <button @click="goBack" class="back-btn">◀ 返回</button>
        <h1 class="title">🛡️ 管理员控制台</h1>
      </div>
      <!-- 日程搜索框（日程管理页面显示） -->
      <div v-if="activeTab === 'schedules'" class="header-search">
        <input 
          v-model="searchKeyword" 
          type="text" 
          placeholder="🔍 搜索日程..." 
          class="search-input"
        >
        <span class="search-count">{{ filteredSchedules.length }} 项</span>
      </div>
      <!-- 用户搜索框（用户管理页面显示） -->
      <div v-if="activeTab === 'users'" class="header-search">
        <input 
          v-model="userSearchKeyword" 
          type="text" 
          placeholder="🔍 搜索用户..." 
          class="search-input"
        >
        <span class="search-count">{{ filteredUsers.length }} 人</span>
      </div>
      <div class="header-nav">
        <button @click="activeTab = 'schedules'" :class="['nav-btn', { active: activeTab === 'schedules' }]">
          📅 日程管理
        </button>
        <button @click="activeTab = 'users'" :class="['nav-btn', { active: activeTab === 'users' }]">
          👥 用户管理
        </button>
      </div>
      <div class="admin-info">
        <span>管理员: {{ user.nickname || user.username }}</span>
      </div>
    </header>

    <div class="admin-content">
      <!-- 日程管理标签页 -->
      <div v-if="activeTab === 'schedules'" class="schedules-grid">
        <div 
          v-for="schedule in filteredSchedules" 
          :key="schedule.id" 
          class="schedule-card"
          @click="viewScheduleDetail(schedule)"
        >
          <div class="card-header">
            <h3>{{ schedule.title }}</h3>
            <span class="status-badge" :class="schedule.status.toLowerCase()">
              {{ schedule.status === 'PUBLISHED' ? '已发布' : '草稿' }}
            </span>
          </div>
          <p class="schedule-content">{{ schedule.content }}</p>
          <div class="card-footer">
            <div class="user-info">
              <img :src="schedule.user.avatar || 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22100%22 height=%22100%22%3E%3Ccircle cx=%2250%22 cy=%2250%22 r=%2250%22 fill=%22%23cccccc%22/%3E%3C/svg%3E'" 
                   alt="头像" class="user-avatar">
              <span>{{ schedule.user.nickname || schedule.user.username }}</span>
            </div>
            <div class="schedule-time">
              <span>{{ formatDateTime(schedule.startTime) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 用户管理标签页 -->
      <div v-if="activeTab === 'users'" class="users-container">
        <div class="users-list">
          <div 
            v-for="userItem in filteredUsers" 
            :key="userItem.id" 
            class="user-card"
          >
            <img :src="userItem.avatar || 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22100%22 height=%22100%22%3E%3Ccircle cx=%2250%22 cy=%2250%22 r=%2250%22 fill=%22%23cccccc%22/%3E%3C/svg%3E'" 
                 alt="头像" class="user-avatar-large">
            <div class="user-details">
              <h3 class="user-nickname">{{ userItem.nickname || userItem.username }}</h3>
              <p class="user-username">@{{ userItem.username }}</p>
            </div>
            <button @click.stop="deleteUser(userItem.id)" class="delete-user-btn">🗑️ 删除</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 详情弹窗 -->
    <div v-if="showDetailModal" class="modal-overlay" @click="closeDetail">
      <div class="modal-content" @click.stop>
        <div class="modal-header">
          <h3>📋 日程详情</h3>
          <button class="close-btn" @click="closeDetail">✕</button>
        </div>
        <div class="modal-body">
          <div class="detail-row">
            <label>标题:</label>
            <span>{{ selectedSchedule.title }}</span>
          </div>
          <div class="detail-row">
            <label>内容:</label>
            <p>{{ selectedSchedule.content }}</p>
          </div>
          <div class="detail-row">
            <label>开始时间:</label>
            <span>{{ formatDateTime(selectedSchedule.startTime) }}</span>
          </div>
          <div class="detail-row">
            <label>结束时间:</label>
            <span>{{ formatDateTime(selectedSchedule.endTime) }}</span>
          </div>
          <div class="detail-row">
            <label>发布者:</label>
            <span>{{ selectedSchedule.user.nickname || selectedSchedule.user.username }}</span>
          </div>
          <div class="detail-row">
            <label>状态:</label>
            <span>{{ selectedSchedule.status === 'PUBLISHED' ? '已发布' : '草稿' }}</span>
          </div>
          <div class="detail-row">
            <label>点赞数:</label>
            <span>❤️ {{ selectedSchedule.likeCount || 0 }}</span>
          </div>
        </div>
        <div class="modal-footer">
          <button @click="deleteSchedule(selectedSchedule.id)" class="delete-btn">
            🗑️ 删除此日程
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.admin-container {
  min-height: 100vh;
  background: url('/tokyo-bg.jpg') center/cover no-repeat fixed;
  position: relative;
}

.admin-container::before {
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

.admin-container > * {
  position: relative;
  z-index: 1;
}

.admin-header {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  padding: 20px 40px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  box-shadow: 0 2px 10px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 20px;
  position: absolute;
  top: 20px;
  left: 20px;
  right: 20px;
  z-index: 50;
  flex-wrap: wrap;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 15px;
  min-width: 200px;
}

.back-btn {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  border: none;
  padding: 10px 20px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.3s;
}

.back-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.title {
  font-size: 24px;
  color: #333;
  margin: 0;
}

.admin-info {
  color: #666;
  font-size: 14px;
  white-space: nowrap;
}

.admin-content {
  padding: 130px 40px 30px 40px;
}

.header-search {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  min-width: 250px;
}

.search-input {
  flex: 1;
  padding: 10px 16px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-radius: 8px;
  font-size: 14px;
  background: rgba(255, 255, 255, 0.9);
  transition: all 0.3s;
  min-width: 150px;
}

.search-input:focus {
  outline: none;
  border-color: #667eea;
  background: white;
}

.search-count {
  color: #333;
  font-size: 12px;
  white-space: nowrap;
  background: rgba(102, 126, 234, 0.1);
  padding: 4px 8px;
  border-radius: 4px;
}

.header-nav {
  display: flex;
  gap: 10px;
}

.nav-btn {
  padding: 8px 16px;
  background: rgba(255, 255, 255, 0.5);
  border: 2px solid transparent;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
  color: #666;
  transition: all 0.3s;
}

.nav-btn.active {
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: white;
  border-color: transparent;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.nav-btn:hover:not(.active) {
  background: rgba(255, 255, 255, 0.8);
  color: #333;
}

.schedules-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
  gap: 20px;
}

.schedule-card {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  padding: 20px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.schedule-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.15);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.card-header h3 {
  margin: 0;
  font-size: 18px;
  color: #333;
}

.status-badge {
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.status-badge.published {
  background: #4caf50;
  color: white;
}

.status-badge.draft {
  background: #ff9800;
  color: white;
}

.schedule-content {
  color: #666;
  margin: 15px 0;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 15px;
  border-top: 1px solid #eee;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
}

.schedule-time {
  font-size: 12px;
  color: #999;
}

.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 1000;
}

.modal-content {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  border-radius: 16px;
  width: 90%;
  max-width: 600px;
  max-height: 80vh;
  overflow-y: auto;
  box-shadow: 0 20px 60px rgba(102, 126, 234, 0.2), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.modal-header {
  padding: 20px 30px;
  border-bottom: 1px solid #eee;
  display: flex;
  justify-content: space-between;
  align-items: center;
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
  transition: color 0.3s;
}

.close-btn:hover {
  color: #333;
}

.modal-body {
  padding: 30px;
}

.detail-row {
  margin-bottom: 20px;
}

.detail-row label {
  display: block;
  font-weight: 600;
  color: #333;
  margin-bottom: 8px;
}

.detail-row span, .detail-row p {
  color: #666;
  line-height: 1.6;
}

.modal-footer {
  padding: 20px 30px;
  border-top: 1px solid #eee;
  display: flex;
  justify-content: flex-end;
}

.delete-btn {
  background: linear-gradient(135deg, #f44336, #e91e63);
  color: white;
  border: none;
  padding: 12px 30px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 16px;
  font-weight: 500;
  transition: all 0.3s;
}

.delete-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(244, 67, 54, 0.4);
}

/* 用户管理样式 */
.users-container {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.users-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.user-card {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  border-radius: 12px;
  padding: 16px 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  transition: all 0.3s;
}

.user-card:hover {
  transform: translateX(5px);
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.25);
}

.user-avatar-large {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid rgba(102, 126, 234, 0.3);
  flex-shrink: 0;
}

.user-details {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.user-nickname {
  margin: 0;
  color: #333;
  font-size: 16px;
  font-weight: 500;
}

.user-username {
  margin: 0;
  color: #999;
  font-size: 13px;
}

.delete-user-btn {
  background: linear-gradient(135deg, #f44336, #e91e63);
  color: white;
  border: none;
  padding: 8px 16px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.3s;
  white-space: nowrap;
  flex-shrink: 0;
}

.delete-user-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(244, 67, 54, 0.4);
}
</style>
