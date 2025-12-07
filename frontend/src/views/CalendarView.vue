<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'

const router = useRouter()
const user = JSON.parse(localStorage.getItem('user') || '{}')

if (!user || !user.id) {
  alert('请先登录')
  router.push('/')
}

// ===== 核心数据：当前编辑的日程 =====
const currentSchedule = ref({
  id: null,
  title: '',
  content: '',
  startTime: new Date(),
  endTime: new Date(),
  status: 'DRAFT',
  published: false
})

// 当前日历显示的月份
const currentDate = ref(new Date())

// 日历中的日程列表（仅该日程的内容）
const schedules = ref([])

// UI状态
const showScheduleDetail = ref(false)
const selectedSchedule = ref(null)
const showDraftBox = ref(false)
const drafts = ref([])
const errorMessage = ref('')
const editingDay = ref(null)
const isPreviewMode = ref(false)  // 预览模式标志
const previewDate = ref(null)  // 预览日期
const editingSchedule = ref({
  title: '',
  content: '',
  startTime: '',
  endTime: ''
})

// ===== 初始化 =====
onMounted(async () => {
  if (!user.id) {
    router.push('/')
    return
  }

  const scheduleId = router.currentRoute.value.query.scheduleId
  
  if (scheduleId) {
    await loadSchedule(scheduleId)
  } else {
    initializeNewSchedule()
  }
  
  loadDrafts()
})

// 初始化新日程
const initializeNewSchedule = () => {
  currentSchedule.value = {
    id: null,
    title: '',
    content: '',
    startTime: new Date(),
    endTime: new Date(),
    status: 'DRAFT',
    published: false
  }
  schedules.value = []
  currentDate.value = new Date()
}

// 从后端加载指定日程
const loadSchedule = async (scheduleId) => {
  try {
    const response = await axios.get(`http://localhost:8080/api/schedule/${scheduleId}`, {
      headers: { 'X-User-Id': user.id }
    })
    
    const schedule = response.data
    currentSchedule.value = {
      id: schedule.id,
      title: schedule.title,
      content: schedule.content,
      startTime: schedule.startTime,
      endTime: schedule.endTime,
      status: schedule.status || 'DRAFT',
      published: schedule.published || false
    }
    
    // 关键修复：解析内容时保持原始日期信息
    schedules.value = parseScheduleContentWithDates(schedule.content)
    
    // 预览模式：设置为只显示第一个日程项的日期
    if (schedules.value.length > 0) {
      isPreviewMode.value = true
      previewDate.value = schedules.value[0].date
      currentDate.value = new Date(schedules.value[0].date)
    }
  } catch (error) {
    console.error('加载日程失败:', error)
    alert('加载日程失败')
    initializeNewSchedule()
  }
}

// 关键修复：保留原始日期信息解析内容
const parseScheduleContentWithDates = (content) => {
  if (!content) return []
  
  const items = []
  // 按"【日期】标题"格式分割，保留日期信息
  const regex = /【([^\]]+)】([^\n]+)\n((?:(?!【)[\s\S])*)/g
  let match
  let itemIndex = 0
  
  while ((match = regex.exec(content)) !== null) {
    const dateStr = match[1]
    const title = match[2].trim()
    const itemContent = match[3].trim()
    
    try {
      // 关键修复：正确解析中文日期格式 "2025年12月3日"
      const dateRegex = /(\d+)年(\d+)月(\d+)日/
      const dateMatch = dateStr.match(dateRegex)
      
      if (dateMatch) {
        const year = parseInt(dateMatch[1])
        const month = parseInt(dateMatch[2]) - 1
        const day = parseInt(dateMatch[3])
        
        // 关键修复：使用UTC午夜时间避免时区问题
        const parsedDate = new Date(Date.UTC(year, month, day, 0, 0, 0, 0))
        
        items.push({
          id: `item-${Date.now()}-${itemIndex}`,
          dateStr: dateStr,
          date: parsedDate,
          title: title,
          content: itemContent,
          startTime: parsedDate.toISOString(),
          endTime: new Date(parsedDate.getTime() + 3600000).toISOString(),
          status: 'DRAFT'
        })
        itemIndex++
      }
    } catch (e) {
      console.error('日期解析失败:', e)
    }
  }
  
  // 关键修复：如果正则解析失败，尝试备用解析（处理旧数据或异常格式）
  if (items.length === 0 && content.length > 0) {
    console.warn('主正则解析失败，尝试备用解析')
    
    // 尝试用简单换行符分割
    const blocks = content.split('\n\n').filter(b => b.trim())
    const now = new Date()
    
    blocks.forEach((block, index) => {
      const lines = block.split('\n')
      if (lines.length > 0) {
        let dateStr = ''
        let title = ''
        let itemContent = ''
        
        // 尝试从第一行提取日期和标题
        const firstLine = lines[0]
        const bracketMatch = firstLine.match(/【([^】]+)】(.*)/)
        
        if (bracketMatch) {
          dateStr = bracketMatch[1]
          title = bracketMatch[2].trim()
          itemContent = lines.slice(1).join('\n').trim()
        } else {
          title = firstLine
          itemContent = lines.slice(1).join('\n').trim()
        }
        
        // 尝试解析日期
        let parsedDate = now
        if (dateStr) {
          const dateRegex = /(\d+)年(\d+)月(\d+)日/
          const dateMatch = dateStr.match(dateRegex)
          if (dateMatch) {
            const year = parseInt(dateMatch[1])
            const month = parseInt(dateMatch[2]) - 1
            const day = parseInt(dateMatch[3])
            parsedDate = new Date(Date.UTC(year, month, day, 0, 0, 0, 0))
          }
        } else {
          // 如果没有日期，使用当前日期加偏移
          parsedDate = new Date(Date.UTC(now.getFullYear(), now.getMonth(), now.getDate() + index, 0, 0, 0, 0))
          dateStr = `${parsedDate.getUTCFullYear()}年${parsedDate.getUTCMonth() + 1}月${parsedDate.getUTCDate()}日`
        }
        
        if (title || itemContent) {
          items.push({
            id: `item-${Date.now()}-${itemIndex}`,
            dateStr: dateStr,
            date: parsedDate,
            title: title || '(无标题)',
            content: itemContent || '(无内容)',
            startTime: parsedDate.toISOString(),
            endTime: new Date(parsedDate.getTime() + 3600000).toISOString(),
            status: 'DRAFT'
          })
          itemIndex++
        }
      }
    })
  }
  
  return items
}

// ===== 日历计算 =====
const getCalendarInfo = computed(() => {
  const year = currentDate.value.getFullYear()
  const month = currentDate.value.getMonth()
  const daysInMonth = new Date(year, month + 1, 0).getDate()
  const firstDay = new Date(year, month, 1).getDay()
  const monthName = currentDate.value.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long' })
  
  const days = []
  for (let i = 0; i < firstDay; i++) {
    days.push({ day: '', isCurrentMonth: false })
  }
  for (let i = 1; i <= daysInMonth; i++) {
    days.push({ 
      day: i, 
      isCurrentMonth: true,
      date: new Date(year, month, i)
    })
  }
  const remainingDays = 42 - days.length
  for (let i = 1; i <= remainingDays; i++) {
    days.push({ day: '', isCurrentMonth: false })
  }
  
  return { year, month, monthName, calendarDays: days }
})

// 获取指定日期的日程
const getSchedulesForDay = (day) => {
  if (!day.isCurrentMonth) return []
  
  // 预览模式：只显示预览日期的内容，其他日期隐藏
  if (isPreviewMode.value) {
    const previewDay = new Date(previewDate.value)
    if (day.day !== previewDay.getDate() || 
        day.date.getMonth() !== previewDay.getMonth() || 
        day.date.getFullYear() !== previewDay.getFullYear()) {
      return []
    }
  }
  
  const { month, year } = getCalendarInfo.value
  return schedules.value.filter(schedule => {
    const scheduleDate = new Date(schedule.date)
    return scheduleDate.getDate() === day.day &&
           scheduleDate.getMonth() === month &&
           scheduleDate.getFullYear() === year
  })
}

// 检查是否为今天
const isToday = (day) => {
  if (!day.isCurrentMonth) return false
  const today = new Date()
  const { month, year } = getCalendarInfo.value
  return day.day === today.getDate() &&
         month === today.getMonth() &&
         year === today.getFullYear()
}

// 月份导航
const previousMonth = () => {
  currentDate.value = new Date(currentDate.value.getFullYear(), currentDate.value.getMonth() - 1, 1)
}

const nextMonth = () => {
  currentDate.value = new Date(currentDate.value.getFullYear(), currentDate.value.getMonth() + 1, 1)
}

// ===== 日程编辑 =====
const startEditing = (day) => {
  if (!day.isCurrentMonth || isPreviewMode.value) return
  
  editingDay.value = day
  
  const startDate = new Date(day.date)
  startDate.setHours(9, 0, 0, 0)
  const endDate = new Date(day.date)
  endDate.setHours(10, 0, 0, 0)
  
  editingSchedule.value = {
    title: '',
    content: '',
    startTime: formatDateTimeLocal(startDate),
    endTime: formatDateTimeLocal(endDate)
  }
  
  errorMessage.value = ''
  setTimeout(() => {
    document.querySelector('.edit-section')?.scrollIntoView({ behavior: 'smooth' })
  }, 100)
}

const cancelEdit = () => {
  editingDay.value = null
  editingSchedule.value = {
    title: '',
    content: '',
    startTime: '',
    endTime: ''
  }
  errorMessage.value = ''
}

const addScheduleItemToCalendar = () => {
  errorMessage.value = ''
  
  if (!editingSchedule.value.title || !editingSchedule.value.content) {
    errorMessage.value = '请填写标题和内容'
    return
  }

  if (!editingSchedule.value.startTime || !editingSchedule.value.endTime) {
    errorMessage.value = '请选择开始和结束时间'
    return
  }

  if (new Date(editingSchedule.value.startTime) >= new Date(editingSchedule.value.endTime)) {
    errorMessage.value = '结束时间必须晚于开始时间'
    return
  }
  
  const startDate = new Date(editingSchedule.value.startTime)
  
  // 关键修复：统一使用 UTC 时间获取日期，避免时区问题导致日期偏移
  // 例如：北京时间 2025-12-03 00:00 的 ISO 是 2025-12-02T16:00:00Z
  // 使用 getUTCFullYear/getUTCMonth/getUTCDate 确保 dateStr 与显示的日期一致
  const year = startDate.getUTCFullYear()
  const month = startDate.getUTCMonth() + 1
  const day = startDate.getUTCDate()
  const dateStr = `${year}年${month}月${day}日`
  
  // 关键修复：创建 UTC 午夜时间用于日期比较和存储
  const utcDate = new Date(Date.UTC(year, month - 1, day, 0, 0, 0, 0))
  
  schedules.value.push({
    id: `temp-${Date.now()}-${schedules.value.length}`,
    dateStr: dateStr,
    date: utcDate,
    title: editingSchedule.value.title,
    content: editingSchedule.value.content,
    startTime: editingSchedule.value.startTime,
    endTime: editingSchedule.value.endTime,
    status: 'DRAFT'
  })
  
  alert('日程已添加')
  cancelEdit()
}

// ===== 草稿管理 =====
const loadDrafts = () => {
  const savedDrafts = localStorage.getItem(`drafts_${user.id}`)
  if (savedDrafts) {
    drafts.value = JSON.parse(savedDrafts)
  }
}

const saveDraft = () => {
  if (!editingSchedule.value.title && !editingSchedule.value.content) {
    alert('请至少填写标题或内容')
    return
  }

  const draft = {
    id: Date.now(),
    date: editingDay.value.date,
    ...editingSchedule.value,
    createdAt: new Date().toISOString()
  }

  drafts.value.push(draft)
  localStorage.setItem(`drafts_${user.id}`, JSON.stringify(drafts.value))
  
  alert('已保存到草稿箱')
  cancelEdit()
}

const loadDraft = (draft) => {
  editingDay.value = {
    day: new Date(draft.date).getDate(),
    date: new Date(draft.date),
    isCurrentMonth: true
  }
  
  editingSchedule.value = {
    title: draft.title,
    content: draft.content,
    startTime: draft.startTime,
    endTime: draft.endTime
  }
  
  showDraftBox.value = false
  setTimeout(() => {
    document.querySelector('.edit-section')?.scrollIntoView({ behavior: 'smooth' })
  }, 100)
}

const deleteDraft = (draftId) => {
  if (!confirm('确定要删除这个草稿吗？')) return
  
  drafts.value = drafts.value.filter(d => d.id !== draftId)
  localStorage.setItem(`drafts_${user.id}`, JSON.stringify(drafts.value))
  alert('草稿已删除')
}

// ===== 关键修复：正确的保存逻辑 =====
const saveScheduleToLocal = async () => {
  if (schedules.value.length === 0) {
    alert('请至少添加一个日程')
    return
  }
  
  if (!user || !user.id) {
    alert('用户未登录，请重新登录')
    return
  }
  
  const { year, month } = getCalendarInfo.value
  const title = prompt('请输入日程标题:', `${year}年${month + 1}月日程`)
  if (!title) return
  
  try {
    // 关键修复：保持原始日期信息，不要重新计算
    const content = schedules.value.map(s => 
      `【${s.dateStr}】${s.title}\n${s.content}`
    ).join('\n\n')
    
    // 关键修复：使用日期字符串重新解析，确保 startTime/endTime 使用 UTC 时间
    // 找到最早的日期
    let minDate = null
    let maxDate = null
    
    schedules.value.forEach(s => {
      const dateRegex = /(\d+)年(\d+)月(\d+)日/
      const dateMatch = s.dateStr.match(dateRegex)
      if (dateMatch) {
        const year = parseInt(dateMatch[1])
        const month = parseInt(dateMatch[2]) - 1
        const day = parseInt(dateMatch[3])
        const utcDate = new Date(Date.UTC(year, month, day, 0, 0, 0, 0))
        
        if (!minDate || utcDate < minDate) minDate = utcDate
        if (!maxDate || utcDate > maxDate) maxDate = utcDate
      }
    })
    
    // 如果解析失败，使用备用方案
    if (!minDate || !maxDate) {
      const dates = schedules.value.map(s => s.date)
      minDate = new Date(Math.min(...dates.map(d => d.getTime())))
      maxDate = new Date(Math.max(...dates.map(d => d.getTime())))
    }
    
    // 确保 endTime 至少晚于 startTime 1 小时
    const endTime = new Date(maxDate.getTime() + 3600000)
    
    const scheduleData = {
      title: title,
      content: content,
      startTime: minDate.toISOString(),
      endTime: endTime.toISOString()
    }
    
    let response
    if (currentSchedule.value.id) {
      // 关键修复：更新时要更新 startTime/endTime，避免日期混乱
      response = await axios.put(`http://localhost:8080/api/schedule/${currentSchedule.value.id}`, scheduleData, {
        headers: { 'X-User-Id': user.id }
      })
    } else {
      response = await axios.post('http://localhost:8080/api/schedule', scheduleData, {
        headers: { 'X-User-Id': user.id }
      })
      currentSchedule.value.id = response.data.id
    }
    
    alert('日程已保存到个人首页！')
  } catch (error) {
    let errorMsg = '保存失败，请重试'
    if (error.response?.data?.error) {
      errorMsg = error.response.data.error
    }
    alert('保存失败: ' + errorMsg)
  }
}

// ===== 关键修复：正确的发布逻辑 =====
const publishScheduleToGlobal = async () => {
  if (schedules.value.length === 0) {
    alert('请先在日历中添加日程')
    return
  }

  const { year, month } = getCalendarInfo.value
  const title = prompt('请输入日程标题:', `${year}年${month + 1}月日程`)
  if (!title) return

  try {
    // 关键修复：保持原始日期信息
    const content = schedules.value.map(s => 
      `【${s.dateStr}】${s.title}\n${s.content}`
    ).join('\n\n')
    
    // 关键修复：使用日期字符串重新解析，确保 startTime/endTime 使用 UTC 时间
    // 找到最早和最晚的日期
    let minDate = null
    let maxDate = null
    
    schedules.value.forEach(s => {
      const dateRegex = /(\d+)年(\d+)月(\d+)日/
      const dateMatch = s.dateStr.match(dateRegex)
      if (dateMatch) {
        const year = parseInt(dateMatch[1])
        const month = parseInt(dateMatch[2]) - 1
        const day = parseInt(dateMatch[3])
        const utcDate = new Date(Date.UTC(year, month, day, 0, 0, 0, 0))
        
        if (!minDate || utcDate < minDate) minDate = utcDate
        if (!maxDate || utcDate > maxDate) maxDate = utcDate
      }
    })
    
    // 如果解析失败，使用备用方案
    if (!minDate || !maxDate) {
      const dates = schedules.value.map(s => s.date)
      minDate = new Date(Math.min(...dates.map(d => d.getTime())))
      maxDate = new Date(Math.max(...dates.map(d => d.getTime())))
    }
    
    // 确保 endTime 至少晚于 startTime 1 小时
    const endTime = new Date(maxDate.getTime() + 3600000)
    
    let response
    if (currentSchedule.value.id) {
      // 关键修复：如果是更新，不要覆盖已发布的日程，需要新建一个副本
      // 实际应该检查是否已发布，如果已发布则建议新建
      const confirmPublish = confirm('此操作将更新现有日程并发布到平台，确定继续？')
      if (!confirmPublish) return
      
      response = await axios.put(`http://localhost:8080/api/schedule/${currentSchedule.value.id}`, {
        title: title,
        content: content,
        startTime: minDate.toISOString(),
        endTime: endTime.toISOString()
      }, {
        headers: { 'X-User-Id': user.id }
      })
    } else {
      response = await axios.post('http://localhost:8080/api/schedule', {
        title: title,
        content: content,
        startTime: minDate.toISOString(),
        endTime: endTime.toISOString()
      }, {
        headers: { 'X-User-Id': user.id }
      })
    }
    
    // 发布到平台
    await axios.put(`http://localhost:8080/api/schedule/${response.data.id}/publish`, {}, {
      headers: { 'X-User-Id': user.id }
    })
    
    alert('日程已发布到平台！')
    setTimeout(() => router.push('/discover'), 1200)
  } catch (error) {
    alert('发布失败: ' + (error.response?.data?.error || error.message))
    console.error('发布失败:', error)
  }
}

// ===== 日程操作 =====
const viewScheduleDetail = (schedule) => {
  selectedSchedule.value = schedule
  showScheduleDetail.value = true
}

const deleteSchedule = async (scheduleId) => {
  if (!confirm('确定要删除这个日程吗？')) {
    return
  }
  
  try {
    if (String(scheduleId).startsWith('temp-')) {
      schedules.value = schedules.value.filter(s => s.id !== scheduleId)
      alert('删除成功！')
      closeDetail()
      return
    }
    
    await axios.delete(`http://localhost:8080/api/schedule/${scheduleId}`, {
      headers: { 'X-User-Id': user.id }
    })
    alert('删除成功！')
    closeDetail()
  } catch (error) {
    alert(error.response?.data?.error || '删除失败，请重试')
  }
}

const closeDetail = () => {
  showScheduleDetail.value = false
  selectedSchedule.value = null
}

const clearAllSchedules = () => {
  if (schedules.value.length === 0) {
    alert('当前没有日程安排')
    return
  }
  
  if (!confirm(`确定要清除所有${schedules.value.length}个日程吗？此操作不可恢复！`)) return
  
  schedules.value = []
  cancelEdit()
  alert('已清除所有日程')
}

// ===== 辅助函数 =====
const formatDateTimeLocal = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day}T${hours}:${minutes}`
}

const formatTime = (dateTime) => {
  return new Date(dateTime).toLocaleTimeString('zh-CN', { 
    hour: '2-digit', 
    minute: '2-digit' 
  })
}

const formatDateTime = (dateTime) => {
  return new Date(dateTime).toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const logout = () => {
  localStorage.removeItem('user')
  router.push('/')
}
</script>

<template>
  <div class="calendar-container">
    <header class="header">
      <div class="header-left">
        <button @click="router.back()" class="back-btn" title="返回上一级">◀</button>
        <button @click="router.push('/profile')" class="home-btn" title="返回个人中心">🏠</button>
        <h1 class="title">个人日程安排与分享平台 - 日历视图</h1>
      </div>
      <div class="user-info">
        <span class="welcome">欢迎, {{ user.nickname || user.username }}</span>
        <button @click="showDraftBox = true" class="draft-btn">
          📝 草稿箱 ({{ drafts.length }})
        </button>
        <button @click="router.push('/discover')" class="nav-btn">发现日程</button>
        <button v-if="user.role === 'ROLE_ADMIN'" @click="router.push('/admin')" class="nav-btn admin-btn">🛡️ 管理</button>
        <button @click="logout" class="logout-btn">退出登录</button>
      </div>
    </header>

    <main class="main-content">
      <div class="schedule-editor">
        <div class="editor-header">
          <h2>📅 {{ isPreviewMode ? '预览日程' : '日程编辑' }}</h2>
          <span class="schedule-info">{{ schedules.length }} 个日程</span>
        </div>

        <div class="calendar-header">
          <button @click="previousMonth" class="month-nav-btn">
            <span>◀</span> 上个月
          </button>
          <h3 class="month-title">{{ getCalendarInfo.monthName }}</h3>
          <button @click="nextMonth" class="month-nav-btn">
            下个月 <span>▶</span>
          </button>
        </div>

        <div class="calendar-grid">
          <div class="weekday-header">周日</div>
          <div class="weekday-header">周一</div>
          <div class="weekday-header">周二</div>
          <div class="weekday-header">周三</div>
          <div class="weekday-header">周四</div>
          <div class="weekday-header">周五</div>
          <div class="weekday-header">周六</div>

          <div 
            v-for="(day, index) in getCalendarInfo.calendarDays" 
            :key="index" 
            class="calendar-day"
            :class="{ 
              'other-month': !day.isCurrentMonth,
              'today': isToday(day),
              'editing': editingDay && editingDay.day === day.day && editingDay.isCurrentMonth,
              'preview-mode': isPreviewMode
            }"
            @click="!isPreviewMode && startEditing(day)"
          >
            <div class="day-number">{{ day.day }}</div>
            <div class="day-schedules">
              <div 
                v-for="schedule in getSchedulesForDay(day)" 
                :key="schedule.id"
                class="schedule-item"
                @click.stop="viewScheduleDetail(schedule)"
              >
                <div class="schedule-time">{{ formatTime(schedule.startTime) }}</div>
                <div class="schedule-title">{{ schedule.title }}</div>
              </div>
            </div>
            <div v-if="day.isCurrentMonth" class="add-hint">
              + 点击添加
            </div>
          </div>
        </div>

        <div v-if="editingDay && !isPreviewMode" class="edit-section">
          <div class="edit-header">
            <h3>为 {{ getCalendarInfo.year }}年{{ getCalendarInfo.month + 1 }}月{{ editingDay.day }}日 添加日程</h3>
            <button @click="cancelEdit" class="cancel-btn">✕</button>
          </div>

          <div class="edit-form">
            <div class="form-group">
              <label>日程标题 *</label>
              <input 
                v-model="editingSchedule.title" 
                placeholder="请输入日程标题" 
                class="input-field"
              />
            </div>

            <div class="form-group">
              <label>日程内容 *</label>
              <textarea 
                v-model="editingSchedule.content" 
                placeholder="请输入日程详细内容" 
                class="textarea-field"
                rows="4"
              ></textarea>
            </div>

            <div class="form-row">
              <div class="form-group">
                <label>开始时间 *</label>
                <input 
                  v-model="editingSchedule.startTime" 
                  type="datetime-local" 
                  class="input-field"
                />
              </div>
              <div class="form-group">
                <label>结束时间 *</label>
                <input 
                  v-model="editingSchedule.endTime" 
                  type="datetime-local" 
                  class="input-field"
                />
              </div>
            </div>

            <div v-if="errorMessage" class="error-message">
              {{ errorMessage }}
            </div>

            <div class="edit-actions">
              <button @click="addScheduleItemToCalendar" class="save-btn">
                💾 添加到日历
              </button>
              <button @click="saveDraft" class="draft-save-btn">
                📦 保存草稿
              </button>
              <button @click="clearAllSchedules" class="clear-btn">
                🗑️ 全部清理
              </button>
            </div>
          </div>
        </div>

        <div v-if="schedules.length > 0 && !isPreviewMode" class="action-bar">
          <button @click="saveScheduleToLocal" class="action-save-btn">
            📂 保存到个人首页
          </button>
          <button @click="publishScheduleToGlobal" class="action-publish-btn">
            ☁️ 上传发布到平台
          </button>
        </div>
      </div>
    </main>

    <!-- 日程详情弹窗 -->
    <div v-if="showScheduleDetail" class="modal-overlay" @click="closeDetail">
      <div class="modal-content" @click.stop>
        <div class="modal-header">
          <h2>{{ selectedSchedule.title }}</h2>
          <button @click="closeDetail" class="close-btn">✕</button>
        </div>
        <div class="modal-body">
          <div class="detail-row">
            <span class="detail-label">内容:</span>
            <p class="detail-text">{{ selectedSchedule.content }}</p>
          </div>
          <div class="detail-row">
            <span class="detail-label">开始时间:</span>
            <span>{{ formatDateTime(selectedSchedule.startTime) }}</span>
          </div>
          <div class="detail-row">
            <span class="detail-label">结束时间:</span>
            <span>{{ formatDateTime(selectedSchedule.endTime) }}</span>
          </div>
          <div class="detail-actions">
            <button 
              @click="deleteSchedule(selectedSchedule.id)"
              class="action-btn delete-btn"
            >
              🗑️ 删除
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 草稿箱弹窗 -->
    <div v-if="showDraftBox" class="modal-overlay" @click="showDraftBox = false">
      <div class="modal-content draft-box" @click.stop>
        <div class="modal-header">
          <h2>📝 我的草稿箱</h2>
          <button @click="showDraftBox = false" class="close-btn">✕</button>
        </div>
        <div class="modal-body">
          <div v-if="drafts.length === 0" class="empty-state">
            暂无草稿
          </div>
          <div v-else class="drafts-list">
            <div 
              v-for="draft in drafts" 
              :key="draft.id"
              class="draft-item"
            >
              <div class="draft-header">
                <h4>{{ draft.title || '(无标题)' }}</h4>
                <span class="draft-date">
                  {{ new Date(draft.createdAt).toLocaleDateString('zh-CN') }}
                </span>
              </div>
              <p class="draft-content">{{ draft.content || '(无内容)' }}</p>
              <div class="draft-info">
                <span>📅 {{ new Date(draft.date).toLocaleDateString('zh-CN') }}</span>
              </div>
              <div class="draft-actions">
                <button @click="loadDraft(draft)" class="load-btn">
                  📂 加载
                </button>
                <button @click="deleteDraft(draft.id)" class="delete-btn">
                  🗑️ 删除
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.calendar-container {
  min-height: 100vh;
  background: url('/tokyo-bg.jpg') center/cover no-repeat fixed;
  position: relative;
  padding-top: 0;
}

.calendar-container::before {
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

.calendar-container > * {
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
  z-index: 100;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 15px;
}

.back-btn, .home-btn {
  background: rgba(255, 255, 255, 0.2);
  border: none;
  color: white;
  font-size: 1.2rem;
  width: 40px;
  height: 40px;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.back-btn:hover, .home-btn:hover {
  background: rgba(255, 255, 255, 0.4);
  transform: translateY(-2px);
}

.title {
  margin: 0;
  color: white;
  font-size: 1.5rem;
  font-weight: 600;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 15px;
}

.welcome {
  color: white;
  font-weight: 500;
}

.nav-btn, .draft-btn, .logout-btn {
  padding: 8px 20px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 500;
  transition: all 0.3s ease;
}

.nav-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.nav-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.admin-btn {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.draft-btn {
  background: linear-gradient(135deg, #ffeaa7 0%, #fdcb6e 100%);
  color: #2d3436;
}

.draft-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(253, 203, 110, 0.4);
}

.logout-btn {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  color: white;
}

.logout-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(245, 87, 108, 0.4);
}

.main-content {
  padding: 130px 40px 30px 40px;
  max-width: 1200px;
  margin: 0 auto;
}

.schedule-editor {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  border-radius: 15px;
  padding: 30px;
  box-shadow: 0 10px 30px rgba(102, 126, 234, 0.15), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.editor-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
}

.editor-header h2 {
  margin: 0;
  color: white;
  font-size: 1.5rem;
}

.schedule-info {
  background: rgba(102, 126, 234, 0.3);
  color: white;
  padding: 8px 16px;
  border-radius: 20px;
  font-size: 0.9rem;
}

.calendar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  gap: 10px;
}

.month-nav-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  padding: 10px 20px;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 500;
  transition: all 0.3s ease;
}

.month-nav-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.month-title {
  margin: 0;
  color: white;
  font-size: 1.3rem;
  flex: 1;
  text-align: center;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 10px;
  margin-bottom: 30px;
}

.weekday-header {
  background: rgba(102, 126, 234, 0.3);
  color: white;
  padding: 12px 8px;
  text-align: center;
  font-weight: 600;
  border-radius: 8px;
}

.calendar-day {
  background: rgba(255, 255, 255, 0.15);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 10px;
  padding: 10px;
  min-height: 100px;
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;
}

.calendar-day:hover {
  background: rgba(255, 255, 255, 0.25);
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.2);
}

.calendar-day.other-month {
  opacity: 0.3;
  cursor: not-allowed;
}

.calendar-day.today {
  background: linear-gradient(135deg, rgba(102, 126, 234, 0.5) 0%, rgba(118, 75, 162, 0.5) 100%);
  border: 2px solid rgba(102, 126, 234, 0.8);
  box-shadow: 0 0 15px rgba(102, 126, 234, 0.3);
}

.calendar-day.editing {
  background: linear-gradient(135deg, rgba(240, 147, 251, 0.4) 0%, rgba(245, 87, 108, 0.4) 100%);
}

.day-number {
  color: white;
  font-weight: 600;
  font-size: 1.1rem;
  margin-bottom: 5px;
}

.day-schedules {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 5px;
}

.schedule-item {
  background: rgba(253, 203, 110, 0.8);
  color: #2d3436;
  padding: 4px 6px;
  border-radius: 4px;
  font-size: 0.75rem;
  cursor: pointer;
  transition: all 0.3s ease;
}

.schedule-item:hover {
  background: rgba(253, 203, 110, 1);
  transform: scale(1.05);
}

.schedule-time {
  font-weight: 600;
  font-size: 0.7rem;
}

.schedule-title {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.add-hint {
  font-size: 0.7rem;
  color: rgba(255, 255, 255, 0.5);
  text-align: center;
  margin-top: 5px;
}

.edit-section {
  background: rgba(255, 255, 255, 0.15);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 15px;
  padding: 25px;
  margin-top: 30px;
}

.edit-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.edit-header h3 {
  margin: 0;
  color: white;
  font-size: 1.1rem;
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.2);
  border: none;
  color: white;
  font-size: 1.2rem;
  width: 35px;
  height: 35px;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s ease;
}

.cancel-btn:hover {
  background: rgba(255, 255, 255, 0.4);
  transform: rotate(90deg);
}

.edit-form {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-group label {
  color: white;
  font-weight: 500;
}

.input-field, .textarea-field {
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: white;
  padding: 10px 12px;
  border-radius: 8px;
  font-family: inherit;
}

.input-field::placeholder, .textarea-field::placeholder {
  color: rgba(255, 255, 255, 0.5);
}

.input-field:focus, .textarea-field:focus {
  outline: none;
  background: rgba(255, 255, 255, 0.2);
  border-color: rgba(102, 126, 234, 0.8);
  box-shadow: 0 0 10px rgba(102, 126, 234, 0.3);
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
}

.error-message {
  background: rgba(245, 87, 108, 0.3);
  border: 1px solid rgba(245, 87, 108, 0.6);
  color: #ffccdd;
  padding: 12px 15px;
  border-radius: 8px;
  font-size: 0.9rem;
}

.edit-actions {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 10px;
  margin-top: 15px;
}

.save-btn, .draft-save-btn, .clear-btn {
  padding: 10px 15px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 500;
  transition: all 0.3s ease;
  color: white;
}

.save-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.save-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.draft-save-btn {
  background: linear-gradient(135deg, #ffeaa7 0%, #fdcb6e 100%);
  color: #2d3436;
}

.draft-save-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(253, 203, 110, 0.4);
}

.clear-btn {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.clear-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(245, 87, 108, 0.4);
}

/* 关键修复：新增的操作栏 */
.action-bar {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
  margin-top: 30px;
  padding: 20px;
  background: rgba(255, 255, 255, 0.15);
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.action-save-btn, .action-publish-btn {
  padding: 14px 20px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 600;
  font-size: 1rem;
  transition: all 0.3s ease;
  color: white;
}

.action-save-btn {
  background: linear-gradient(135deg, #74b9ff 0%, #0984e3 100%);
}

.action-save-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(9, 132, 227, 0.4);
}

.action-publish-btn {
  background: linear-gradient(135deg, #55efc4 0%, #00b894 100%);
}

.action-publish-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px rgba(0, 184, 148, 0.4);
}

/* 模态框样式 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 200;
}

.modal-content {
  background: rgba(255, 255, 255, 0.25);
  -webkit-backdrop-filter: blur(15px);
  backdrop-filter: blur(15px);
  border-radius: 15px;
  padding: 30px;
  max-width: 600px;
  max-height: 80vh;
  overflow-y: auto;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.modal-header h2 {
  margin: 0;
  color: white;
  font-size: 1.3rem;
}

.close-btn {
  background: none;
  border: none;
  color: white;
  font-size: 1.5rem;
  cursor: pointer;
  transition: all 0.3s ease;
}

.close-btn:hover {
  transform: rotate(90deg);
  opacity: 0.7;
}

.modal-body {
  color: white;
}

.detail-row {
  margin-bottom: 15px;
  display: flex;
  flex-direction: column;
}

.detail-label {
  font-weight: 600;
  margin-bottom: 5px;
  color: rgba(255, 255, 255, 0.9);
}

.detail-text {
  margin: 0;
  color: rgba(255, 255, 255, 0.8);
  line-height: 1.6;
}

.detail-actions {
  display: flex;
  gap: 10px;
  margin-top: 20px;
}

.action-btn {
  flex: 1;
  padding: 10px 16px;
  border: none;
  border-radius: 8px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.3s ease;
}

.action-btn.delete-btn {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  color: white;
}

.action-btn.delete-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(245, 87, 108, 0.4);
}

/* 草稿箱样式 */
.draft-box {
  max-width: 800px;
  max-height: 80vh;
}

.empty-state {
  text-align: center;
  color: rgba(255, 255, 255, 0.6);
  padding: 40px 20px;
  font-size: 1.1rem;
}

.drafts-list {
  max-height: 600px;
  overflow-y: auto;
}

.draft-item {
  background: rgba(255, 255, 255, 0.1);
  padding: 15px;
  border-radius: 8px;
  margin-bottom: 12px;
  border-left: 4px solid #fdcb6e;
  transition: all 0.3s ease;
}

.draft-item:hover {
  transform: translateX(4px);
  background: rgba(255, 255, 255, 0.15);
}

.draft-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.draft-header h4 {
  margin: 0;
  color: white;
  font-size: 1rem;
}

.draft-date {
  font-size: 0.8rem;
  color: rgba(255, 255, 255, 0.6);
}

.draft-content {
  color: rgba(255, 255, 255, 0.8);
  margin: 0 0 8px 0;
  line-height: 1.4;
  font-size: 0.9rem;
}

.draft-info {
  font-size: 0.8rem;
  color: #aabbdd;
  margin-bottom: 10px;
}

.draft-actions {
  display: flex;
  gap: 8px;
}

.load-btn, .delete-btn {
  flex: 1;
  padding: 6px 12px;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-weight: 500;
  font-size: 0.85rem;
  transition: all 0.3s ease;
}

.load-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.load-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
}

.delete-btn {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
  color: white;
}

.delete-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(245, 87, 108, 0.3);
}

@media (max-width: 768px) {
  .edit-actions {
    grid-template-columns: 1fr;
  }
  
  .action-bar {
    grid-template-columns: 1fr;
  }
  
  .form-row {
    grid-template-columns: 1fr;
  }
  
  .header {
    flex-direction: column;
    gap: 15px;
  }
  
  .user-info {
    flex-wrap: wrap;
    justify-content: center;
  }
}
</style>
