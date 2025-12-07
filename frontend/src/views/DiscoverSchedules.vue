<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'

const router = useRouter()
const user = JSON.parse(localStorage.getItem('user') || '{}')

// 检查是否为管理员
const isAdmin = computed(() => user.role === 'ROLE_ADMIN')

// 检查是否可以删除日程（用户自己的或管理员）
const canDelete = (schedule) => {
  return isAdmin.value || schedule.user.id === user.id
}

const publicSchedules = ref([])
const currentPage = ref(1)
const itemsPerPage = 9  // 每页9张卡片
const paginatedSchedules = computed(() => {
  const start = (currentPage.value - 1) * itemsPerPage
  const end = start + itemsPerPage
  return publicSchedules.value.slice(start, end)
})
const totalPages = computed(() => {
  return Math.ceil(publicSchedules.value.length / itemsPerPage)
})
const hasNextPage = computed(() => currentPage.value < totalPages.value)
const hasPrevPage = computed(() => currentPage.value > 1)

const selectedAuthor = ref(null)
const showAuthorCalendar = ref(false)
const authorSchedules = ref([])
const comments = ref([])
const newComment = ref('')
const likedSchedules = ref(new Set())
const showCommentModal = ref(false)
const selectedSchedule = ref(null)
const searchKeyword = ref('')
const isSearching = ref(false)
const searchResults = ref([])

const currentDate = ref(new Date())
const currentYear = computed(() => currentDate.value.getFullYear())
const currentMonth = computed(() => currentDate.value.getMonth())

const daysInMonth = computed(() => {
  return new Date(currentYear.value, currentMonth.value + 1, 0).getDate()
})

const firstDayOfMonth = computed(() => {
  return new Date(currentYear.value, currentMonth.value, 1).getDay()
})

const monthName = computed(() => {
  return currentDate.value.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long' })
})

const calendarDays = computed(() => {
  const days = []
  const totalDays = daysInMonth.value
  const firstDay = firstDayOfMonth.value
  
  for (let i = 0; i < firstDay; i++) {
    days.push({ day: '', isCurrentMonth: false })
  }
  
  for (let i = 1; i <= totalDays; i++) {
    days.push({ 
      day: i, 
      isCurrentMonth: true,
      date: new Date(currentYear.value, currentMonth.value, i)
    })
  }
  
  const remainingDays = 42 - days.length
  for (let i = 1; i <= remainingDays; i++) {
    days.push({ day: '', isCurrentMonth: false })
  }
  
  return days
})

const getSchedulesForDay = (day) => {
  if (!day.isCurrentMonth) return []
  
  return authorSchedules.value.filter(schedule => {
    const scheduleDate = new Date(schedule.startTime)
    return scheduleDate.getDate() === day.day &&
           scheduleDate.getMonth() === currentMonth.value &&
           scheduleDate.getFullYear() === currentYear.value
  })
}

const previousMonth = () => {
  currentDate.value = new Date(currentYear.value, currentMonth.value - 1, 1)
}

const nextMonth = () => {
  currentDate.value = new Date(currentYear.value, currentMonth.value + 1, 1)
}

// 从日程内容中提取第一个日程项的信息
const getFirstScheduleInfo = (content) => {
  if (!content) return { title: '(无标题)', preview: '', dateStr: '' }
  
  // 尝试用正则表达式解析 【日期】标题\n内容 格式
  const regex = /【([^\]]+)】([^\n]+)\n((?:(?!【)[\s\S])*)/
  const match = content.match(regex)
  
  if (match) {
    const dateStr = match[1]
    const title = match[2].trim()
    const contentText = match[3].trim()
    const preview = contentText.substring(0, 80)
    
    return {
      title: title || '(无标题)',
      preview: preview,
      dateStr: dateStr
    }
  }
  
  // 备用解析
  return {
    title: '(无标题)',
    preview: content.substring(0, 80),
    dateStr: ''
  }
}

// 删除已发布的日程（只删除平台发布，不影响个人中心）
const deletePublishedSchedule = async (schedule) => {
  const confirmMsg = isAdmin.value 
    ? `管理员确认删除 "${schedule.title}" ？`
    : `确认从平台删除 "${schedule.title}" ？\n\n注：只删除平台发布的版本，个人中心的原始日程不受影响`
  
  if (!confirm(confirmMsg)) return
  
  try {
    await axios.delete(`http://localhost:8080/api/schedule/${schedule.id}`, {
      headers: { 'X-User-Id': user.id }
    })
    
    alert('已从平台删除')
    await fetchPublicSchedules()
  } catch (error) {
    const errorMsg = error.response?.data?.error || '删除失败，请重试'
    alert(errorMsg)
  }
}

// 搜索日程
const searchSchedules = async () => {
  if (!searchKeyword.value.trim()) {
    isSearching.value = false
    await fetchPublicSchedules()
    return
  }

  try {
    isSearching.value = true
    const response = await axios.get(
      'http://localhost:8080/api/schedule/search',
      {
        params: { keyword: searchKeyword.value },
        headers: { 'X-User-Id': user.id }
      }
    )
    searchResults.value = response.data
    publicSchedules.value = response.data
    
    for (const schedule of searchResults.value) {
      checkLiked(schedule.id)
    }
  } catch (error) {
    console.error('搜索失败:', error)
    alert('搜索失败，请重试')
  }
}

// 清空搜索
const clearSearch = () => {
  searchKeyword.value = ''
  isSearching.value = false
  searchResults.value = []
  fetchPublicSchedules()
}

// 登出
const logout = () => {
  localStorage.removeItem('user')
  router.push('/')
}

const fetchPublicSchedules = async () => {
  try {
    const response = await axios.get('http://localhost:8080/api/schedule/public')
    publicSchedules.value = response.data
    
    for (const schedule of publicSchedules.value) {
      checkLiked(schedule.id)
    }
  } catch (error) {
    console.error('获取公开日程失败:', error)
  }
}

const checkLiked = async (scheduleId) => {
  try {
    const response = await axios.get(
      `http://localhost:8080/api/schedule/${scheduleId}/liked`,
      { headers: { 'X-User-Id': user.id } }
    )
    if (response.data.liked) {
      likedSchedules.value.add(scheduleId)
    }
  } catch (error) {
    console.error('检查点赞状态失败:', error)
  }
}

const viewAuthorCalendar = async (schedule) => {
  selectedAuthor.value = schedule.user
  showAuthorCalendar.value = true
  
  try {
    // 只获取该作者的所有公开日程
    const response = await axios.get(
      `http://localhost:8080/api/user/${schedule.user.id}/published-schedules`,
      { headers: { 'X-User-Id': user.id } }
    )
    // 直接使用返回的日程，不需要过滤
    authorSchedules.value = response.data
  } catch (error) {
    console.error('获取作者日程失败:', error)
    alert('获取作者日程失败，请重试')
  }
}

const openScheduleCalendar = (schedule) => {
  // 跳转到日历视图，传递scheduleId
  router.push(`/calendar?scheduleId=${schedule.id}`)
}

const closeAuthorCalendar = () => {
  showAuthorCalendar.value = false
  selectedAuthor.value = null
  authorSchedules.value = []
}

// 分页相关函数
const nextPage = () => {
  if (hasNextPage.value) {
    currentPage.value++
    // 滚动到顶部
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}

const prevPage = () => {
  if (hasPrevPage.value) {
    currentPage.value--
    // 滚动到顶部
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}

const goToPage = (page) => {
  if (page >= 1 && page <= totalPages.value) {
    currentPage.value = page
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }
}

const toggleLike = async (schedule) => {
  try {
    const response = await axios.post(
      `http://localhost:8080/api/schedule/${schedule.id}/like`,
      {},
      { headers: { 'X-User-Id': user.id } }
    )
    
    if (response.data.liked) {
      likedSchedules.value.add(schedule.id)
    } else {
      likedSchedules.value.delete(schedule.id)
    }
    
    schedule.likeCount = response.data.likeCount
  } catch (error) {
    console.error('点赞失败:', error)
  }
}

const openCommentModal = async (schedule) => {
  selectedSchedule.value = schedule
  showCommentModal.value = true
  await fetchComments(schedule.id)
}

const closeCommentModal = () => {
  showCommentModal.value = false
  selectedSchedule.value = null
  comments.value = []
  newComment.value = ''
}

const fetchComments = async (scheduleId) => {
  try {
    const response = await axios.get(
      `http://localhost:8080/api/comment/schedule/${scheduleId}`
    )
    comments.value = response.data
  } catch (error) {
    console.error('获取评论失败:', error)
  }
}

const addComment = async () => {
  const trimmedComment = newComment.value.trim()
  
  if (!trimmedComment) {
    alert('请输入评论内容')
    return
  }

  try {
    const user = JSON.parse(localStorage.getItem('user'))
    
    const response = await axios.post(
      'http://localhost:8080/api/comment',
      {
        scheduleId: selectedSchedule.value.id,
        content: trimmedComment
      },
      { headers: { 'X-User-Id': user.id } }
    )
    
    // 先清空输入框
    newComment.value = ''
    
    // 再刷新评论列表
    await fetchComments(selectedSchedule.value.id)
    
    alert('评论发表成功!')
  } catch (error) {
    alert(error.response?.data?.error || '评论失败，请重试')
  }
}

const importSchedule = async (scheduleId) => {
  if (!confirm('确定要导入这个日程到你的日历吗？')) return

  try {
    await axios.post(
      `http://localhost:8080/api/schedule/${scheduleId}/import`,
      {},
      { headers: { 'X-User-Id': user.id } }
    )
    
    alert('导入成功！可以在个人中心查看')
  } catch (error) {
    alert('导入失败，请重试')
  }
}

// 格式化评论时间
const formatCommentTime = (dateTime) => {
  if (!dateTime) return ''
  
  const now = new Date()
  const commentTime = new Date(dateTime)
  const diffMs = now - commentTime
  const diffMins = Math.floor(diffMs / 60000)
  const diffHours = Math.floor(diffMs / 3600000)
  const diffDays = Math.floor(diffMs / 86400000)
  
  if (diffMins < 1) return '刚刚'
  if (diffMins < 60) return `${diffMins}分钟前`
  if (diffHours < 24) return `${diffHours}小时前`
  if (diffDays < 7) return `${diffDays}天前`
  
  return commentTime.toLocaleDateString('zh-CN')
}

onMounted(() => {
  if (!user.id) {
    router.push('/')
    return
  }
  fetchPublicSchedules()
})
</script>

<template>
  <div class="discover-container">
    <header class="header">
      <div class="header-left">
        <button @click="router.back()" class="back-btn" title="返回上一级">◀</button>
        <button @click="router.push('/profile')" class="home-btn" title="返回个人中心">🏠</button>
        <h1 class="title">🌟 发现精彩日程</h1>
      </div>
      
      <!-- 搜索框 -->
      <div class="search-wrapper">
        <input 
          v-model="searchKeyword"
          @keyup.enter="searchSchedules"
          type="text" 
          placeholder="搜索日程标题或创建者..." 
          class="search-input"
        />
        <button @click="searchSchedules" class="search-btn">🔍</button>
        <button v-if="isSearching" @click="clearSearch" class="clear-search-btn">✕</button>
      </div>
      
      <div class="nav-buttons">
        <button @click="router.push('/calendar')" class="nav-btn">日历视图</button>
        <button v-if="isAdmin" @click="router.push('/admin')" class="nav-btn admin-btn">🛡️ 管理</button>
        <button @click="logout" class="nav-btn logout-btn">🚪 退出</button>
      </div>
    </header>

    <main class="main-content">
      <div v-if="publicSchedules.length === 0" class="empty-state">
        <div class="empty-icon">📅</div>
        <p>暂无公开日程</p>
      </div>

      <div v-else class="schedules-grid">
        <div 
          v-for="schedule in paginatedSchedules" 
          :key="schedule.id"
          class="schedule-card"
          @click="viewAuthorCalendar(schedule)"
        >
          <div class="author-info">
            <img 
              :src="schedule.user.avatar || 'data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' width=\'100\' height=\'100\'%3E%3Ccircle cx=\'50\' cy=\'50\' r=\'50\' fill=\'%23cccccc\'/%3E%3C/svg%3E'" 
              alt="头像" 
              class="author-avatar"
            >
            <div class="author-details">
              <h4 class="author-nickname">{{ schedule.user.nickname || schedule.user.username }}</h4>
              <span class="author-username">@{{ schedule.user.username }}</span>
            </div>
          </div>

          <div class="card-content">
            <h3 class="schedule-title">{{ getFirstScheduleInfo(schedule.content).title }}</h3>
            <p class="schedule-desc">{{ getFirstScheduleInfo(schedule.content).preview }}{{ getFirstScheduleInfo(schedule.content).preview.length > 0 && schedule.content.length > 80 ? '...' : '' }}</p>
          </div>

          <div class="card-actions">
            <button 
              @click.stop="openScheduleCalendar(schedule)" 
              class="action-btn view-btn"
              title="查看日历视图"
            >
              📅 <span>查看</span>
            </button>
            <button 
              @click.stop="toggleLike(schedule)" 
              class="action-btn"
              :class="{ liked: likedSchedules.has(schedule.id) }"
            >
              {{ likedSchedules.has(schedule.id) ? '❤️' : '🤍' }} 
              <span>{{ schedule.likeCount || 0 }}</span>
            </button>
            <button @click.stop="openCommentModal(schedule)" class="action-btn">
              💬 <span>评论</span>
            </button>
            <button @click.stop="importSchedule(schedule.id)" class="action-btn">
              📥 <span>导入</span>
            </button>
            <button 
              v-if="canDelete(schedule)"
              @click.stop="deletePublishedSchedule(schedule)" 
              class="action-btn delete-btn"
              :title="isAdmin ? '管理员删除' : '删除我的发布'"
            >
              🗑️ <span>删除</span>
            </button>
          </div>
        </div>
      </div>

      <!-- 分页控件 -->
      <div v-if="!isSearching && totalPages > 1" class="pagination-container">
        <button 
          @click="prevPage" 
          :disabled="!hasPrevPage"
          class="pagination-btn"
        >
          ◀ 上一页
        </button>

        <div class="pagination-info">
          <span>第 {{ currentPage }} / {{ totalPages }} 页</span>
        </div>

        <div class="pagination-pages">
          <button 
            v-for="page in totalPages" 
            :key="page"
            @click="goToPage(page)"
            :class="{ active: page === currentPage }"
            class="page-btn"
          >
            {{ page }}
          </button>
        </div>

        <button 
          @click="nextPage" 
          :disabled="!hasNextPage"
          class="pagination-btn"
        >
          下一页 ▶
        </button>
      </div>
    </main>

    <!-- 作者日历视图弹窗 -->
    <div v-if="showAuthorCalendar" class="modal-overlay" @click="closeAuthorCalendar">
      <div class="modal-content calendar-modal" @click.stop>
        <div class="modal-header">
          <div class="author-info-header">
            <img :src="selectedAuthor.avatar" alt="头像" class="author-avatar-large">
            <div>
              <h3>{{ selectedAuthor.nickname || selectedAuthor.username }} 的日历</h3>
              <span class="subtitle">@{{ selectedAuthor.username }}</span>
            </div>
          </div>
          <button class="close-btn" @click="closeAuthorCalendar">✕</button>
        </div>

        <div class="calendar-wrapper">
          <div class="calendar-header">
            <button @click="previousMonth" class="month-btn">◀</button>
            <span class="month-display">{{ monthName }}</span>
            <button @click="nextMonth" class="month-btn">▶</button>
          </div>

          <div class="calendar-grid">
            <div class="calendar-weekday" v-for="day in ['日', '一', '二', '三', '四', '五', '六']" :key="day">
              {{ day }}
            </div>
            
            <div 
              v-for="(dayObj, index) in calendarDays"
              :key="index"
              class="calendar-day"
              :class="{ 'other-month': !dayObj.isCurrentMonth }"
            >
              <div class="day-number">{{ dayObj.day }}</div>
              <div class="day-schedules">
                <div 
                  v-for="schedule in getSchedulesForDay(dayObj)"
                  :key="schedule.id"
                  class="schedule-item"
                >
                  <div class="schedule-dot"></div>
                  <span class="schedule-text">{{ schedule.title }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 评论弹窗 -->
    <div v-if="showCommentModal" class="modal-overlay" @click="closeCommentModal">
      <div class="modal-content comment-modal" @click.stop>
        <div class="modal-header">
          <h3>💬 评论</h3>
          <button class="close-btn" @click="closeCommentModal">✕</button>
        </div>

        <div class="modal-body">
          <div class="schedule-info">
            <h4>{{ selectedSchedule?.title }}</h4>
            <p>{{ selectedSchedule?.content }}</p>
          </div>

          <div class="comment-input-area">
            <textarea 
              v-model="newComment"
              placeholder="写下你的评论..."
              class="comment-input"
            ></textarea>
            <button @click="addComment" class="submit-comment-btn">发表评论</button>
          </div>

          <div class="comments-list">
            <div v-if="comments.length === 0" class="no-comments">
              暂无评论，快来抢沙发吧~
            </div>
            <div v-for="comment in comments" :key="comment.id" class="comment-item">
              <img :src="comment.user.avatar || 'data:image/svg+xml,%3Csvg xmlns=%22http://www.w3.org/2000/svg%22 width=%22100%22 height=%22100%22%3E%3Ccircle cx=%2250%22 cy=%2250%22 r=%2250%22 fill=%22%23cccccc%22/%3E%3C/svg%3E'" alt="头像" class="comment-avatar">
              <div class="comment-body">
                <div class="comment-header">
                  <span class="commenter-name">{{ comment.user.nickname || comment.user.username }}</span>
                  <span class="comment-time">{{ formatCommentTime(comment.createTime) }}</span>
                </div>
                <p class="comment-content">{{ comment.content }}</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.discover-container {
  min-height: 100vh;
  background: url('/tokyo-bg.jpg') center/cover no-repeat fixed;
  position: relative;
  padding-top: 0;
}

.discover-container::before {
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

.discover-container > * {
  position: relative;
  z-index: 1;
}

.header {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  padding: 20px 40px;
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-radius: 20px;
  position: absolute;
  top: 20px;
  left: 20px;
  right: 20px;
  z-index: 50;
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 15px;
}

.back-btn,
.home-btn {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: none;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  font-size: 18px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
  flex-shrink: 0;
}

.back-btn:hover,
.home-btn:hover {
  transform: scale(1.1);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.title {
  color: #667eea;
  margin: 0;
  font-size: 1.8rem;
  font-weight: 600;
}

/* 搜索框样式 */
.search-wrapper {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  max-width: 400px;
  margin: 0 30px;
}

.search-input {
  flex: 1;
  padding: 10px 16px;
  border: none;
  border-radius: 25px;
  background: rgba(255, 255, 255, 0.9);
  color: #333;
  font-size: 14px;
  outline: none;
  transition: all 0.3s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.search-input:focus {
  background: white;
  box-shadow: 0 2px 12px rgba(102, 126, 234, 0.3);
  transform: scale(1.02);
}

.search-input::placeholder {
  color: #999;
}

.search-btn {
  padding: 8px 12px;
  border: none;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  font-size: 16px;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.search-btn:hover {
  transform: scale(1.1);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.clear-search-btn {
  padding: 6px 10px;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.5);
  color: #666;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  justify-content: center;
}

.clear-search-btn:hover {
  background: rgba(255, 255, 255, 0.8);
}

.nav-buttons {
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
}

.nav-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.admin-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.logout-btn {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.main-content {
  padding: 80px 40px 40px 40px;
  max-width: 1400px;
  margin: 0 auto;
}

.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 80px 40px;
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 20px;
  margin-top: 40px;
  box-shadow: 0 8px 32px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  min-height: 300px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.empty-icon {
  font-size: 80px;
  margin-bottom: 25px;
  opacity: 0.7;
}

.empty-state p {
  color: #667eea;
  font-size: 20px;
  margin: 0;
  font-weight: 500;
}

.schedules-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 25px;
  margin-top: 40px;
  padding: 0 40px 40px 40px;
}

.schedule-card {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  border-radius: 15px;
  padding: 24px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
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

.author-info {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 18px;
  padding-bottom: 16px;
  border-bottom: 2px solid rgba(255, 255, 255, 0.3);
}

.author-avatar {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid #667eea;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
}

.author-details {
  flex: 1;
  min-width: 0;
}

.author-nickname {
  margin: 0;
  color: #2d3436;
  font-size: 15px;
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.author-username {
  color: #999;
  font-size: 12px;
  margin-top: 3px;
  display: block;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-content {
  flex: 1;
  margin-bottom: 18px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.schedule-title {
  color: #2d3436;
  font-size: 17px;
  font-weight: 700;
  margin: 0;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.schedule-desc {
  color: #636e72;
  font-size: 13px;
  margin: 0;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-actions {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  padding-top: 16px;
  border-top: 2px solid rgba(255, 255, 255, 0.3);
}

.action-btn {
  padding: 10px 12px;
  border: none;
  border-radius: 8px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.3s ease;
  background: #f0f0f0;
  color: #2d3436;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  font-weight: 500;
  white-space: nowrap;
}

.action-btn:hover {
  transform: translateY(-3px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  background: #e8e8e8;
}

.action-btn.liked {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  color: white;
}

.action-btn.delete-btn {
  background: linear-gradient(135deg, #ff6b6b 0%, #ee5a6f 100%);
  color: white;
}

.action-btn.delete-btn:hover {
  background: linear-gradient(135deg, #ff5252 0%, #e53935 100%);
  transform: translateY(-3px);
  box-shadow: 0 6px 15px rgba(255, 107, 107, 0.4);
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
  border-radius: 15px;
  max-width: 900px;
  width: 90%;
  max-height: 85vh;
  overflow-y: auto;
  box-shadow: 0 20px 60px rgba(102, 126, 234, 0.2), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.modal-header {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 20px 30px;
  border-radius: 15px 15px 0 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: sticky;
  top: 0;
  z-index: 10;
}

.author-info-header {
  display: flex;
  align-items: center;
  gap: 15px;
}

.author-avatar-large {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  border: 3px solid white;
}

.modal-header h3 {
  margin: 0;
  font-size: 1.3rem;
}

.subtitle {
  color: rgba(255, 255, 255, 0.8);
  font-size: 0.9rem;
}

.close-btn {
  background: rgba(255, 255, 255, 0.2);
  border: none;
  color: white;
  font-size: 1.5rem;
  width: 35px;
  height: 35px;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s ease;
}

.close-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: rotate(90deg);
}

.calendar-wrapper {
  padding: 30px;
}

.calendar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.month-btn {
  background: #667eea;
  color: white;
  border: none;
  padding: 8px 15px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 16px;
}

.month-btn:hover {
  background: #764ba2;
}

.month-display {
  font-size: 1.3rem;
  font-weight: 600;
  color: #333;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 10px;
}

.calendar-weekday {
  text-align: center;
  padding: 10px;
  font-weight: 600;
  color: #667eea;
  background: #f0f0f0;
  border-radius: 5px;
}

.calendar-day {
  min-height: 100px;
  padding: 8px;
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(10px);
  backdrop-filter: blur(10px);
}

.calendar-day.other-month {
  background: #f9f9f9;
  opacity: 0.5;
}

.day-number {
  font-weight: 600;
  color: #333;
  margin-bottom: 5px;
}

.day-schedules {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.schedule-item {
  background: #e3f2fd;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 5px;
}

.schedule-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #667eea;
}

.schedule-text {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: #333;
}

.modal-body {
  padding: 30px;
}

.schedule-info {
  margin-bottom: 20px;
  padding: 15px;
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(10px);
  backdrop-filter: blur(10px);
  border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.schedule-info h4 {
  margin: 0 0 10px 0;
  color: #333;
}

.schedule-info p {
  margin: 0;
  color: #666;
  line-height: 1.6;
}

.comment-input-area {
  margin-bottom: 25px;
}

.comment-input {
  width: 100%;
  padding: 12px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  resize: vertical;
  min-height: 80px;
  box-sizing: border-box;
  background: rgba(255, 255, 255, 0.8);
  -webkit-backdrop-filter: blur(10px);
  backdrop-filter: blur(10px);
}

.comment-input:focus {
  outline: none;
  border-color: #667eea;
}

.submit-comment-btn {
  margin-top: 10px;
  padding: 10px 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 500;
  transition: all 0.3s ease;
}

.submit-comment-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.no-comments {
  text-align: center;
  padding: 40px;
  color: #999;
  font-size: 16px;
}

.comment-item {
  display: flex;
  gap: 12px;
  background: #f9f9f9;
  padding: 15px;
  border-radius: 10px;
  border-left: 4px solid #667eea;
}

.comment-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.comment-body {
  flex: 1;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
}

.commenter-name {
  font-weight: 600;
  color: #333;
}

.comment-time {
  color: #999;
  font-size: 0.85rem;
}

.comment-content {
  margin: 0;
  color: #333;
  line-height: 1.5;
}

/* 分页样式 */
.pagination-container {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 20px;
  margin: 60px 0 40px 0;
  padding: 30px 40px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 20px;
  -webkit-backdrop-filter: blur(10px);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.2);
  flex-wrap: wrap;
}

.pagination-btn {
  padding: 12px 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  min-width: 100px;
}

.pagination-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(102, 126, 234, 0.4);
}

.pagination-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.pagination-info {
  font-size: 16px;
  font-weight: 600;
  color: #667eea;
  min-width: 100px;
  text-align: center;
}

.pagination-pages {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  justify-content: center;
  min-width: 150px;
}

.page-btn {
  width: 36px;
  height: 36px;
  padding: 0;
  background: rgba(102, 126, 234, 0.2);
  color: #667eea;
  border: 1px solid rgba(102, 126, 234, 0.4);
  border-radius: 6px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
}

.page-btn:hover {
  background: rgba(102, 126, 234, 0.4);
  border-color: rgba(102, 126, 234, 0.7);
}

.page-btn.active {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-color: #667eea;
}

@media (max-width: 768px) {
  .header {
    flex-direction: column;
    gap: 15px;
  }
  
  .main-content {
    padding: 20px 15px;
  }
  
  .schedules-grid {
    grid-template-columns: 1fr;
  }

  .pagination-container {
    flex-direction: column;
    padding: 20px;
  }

  .pagination-pages {
    max-height: 150px;
    overflow-y: auto;
  }
}
</style>
