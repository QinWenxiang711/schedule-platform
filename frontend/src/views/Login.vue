<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'

const username = ref('')
const password = ref('')
const nickname = ref('')
const confirmPassword = ref('')
const isRegisterMode = ref(false)
const isAdminMode = ref(false)
const router = useRouter()
const errorMessage = ref('')

const login = async () => {
  errorMessage.value = ''
  if (!username.value || !password.value) {
    errorMessage.value = '请输入用户名和密码'
    return
  }

  try {
    const response = await axios.post('http://localhost:8080/api/user/login', {
      username: username.value,
      password: password.value
    })
    if (response.data) {
      localStorage.setItem('user', JSON.stringify(response.data))
      
      // 检查是否是管理员登录
      if (isAdminMode.value) {
        if (response.data.role === 'ROLE_ADMIN') {
          alert('管理员登录成功！')
          router.push('/admin')
        } else {
          alert('您不是管理员，无权访问管理面板')
          localStorage.removeItem('user')
          return
        }
      } else {
        alert('登录成功！')
        router.push('/profile')
      }
    }
  } catch (error) {
    errorMessage.value = '登录失败：用户名或密码错误'
    console.error('Login error:', error)
  }
}

const register = async () => {
  errorMessage.value = ''
  
  if (!username.value || !password.value || !confirmPassword.value || !nickname.value) {
    errorMessage.value = '请填写所有字段'
    return
  }
  
  if (password.value !== confirmPassword.value) {
    errorMessage.value = '两次输入的密码不一致'
    return
  }

  if (password.value.length < 4) {
    errorMessage.value = '密码长度至少为4位'
    return
  }

  try {
    const response = await axios.post('http://localhost:8080/api/user/register', {
      username: username.value,
      password: password.value,
      nickname: nickname.value
    })
    if (response.data) {
      alert('注册成功！请登录')
      isRegisterMode.value = false
      password.value = ''
      confirmPassword.value = ''
    }
  } catch (error) {
    if (error.response?.status === 500) {
      errorMessage.value = '注册失败：用户名已存在'
    } else {
      errorMessage.value = '注册失败，请重试'
    }
    console.error('Register error:', error)
  }
}

const toggleMode = () => {
  isRegisterMode.value = !isRegisterMode.value
  errorMessage.value = ''
  password.value = ''
  nickname.value = ''
  confirmPassword.value = ''
}
</script>

<template>
  <div class="login-container">
    <div class="title-wrapper">
      <h1 class="main-title">个人日程安排与分享平台</h1>
    </div>
    
    <div class="login-box">
      <h2 class="form-title">{{ isRegisterMode ? '用户注册' : '用户登录' }}</h2>
      
      <div v-if="isRegisterMode" class="form-group">
        <label>昵称</label>
        <input 
          v-model="nickname" 
          placeholder="请输入昵称" 
          class="input-field"
          @keyup.enter="register()"
        />
      </div>
      
      <div class="form-group">
        <label>用户名</label>
        <input 
          v-model="username" 
          placeholder="请输入用户名" 
          class="input-field"
          @keyup.enter="isRegisterMode ? register() : login()"
        />
      </div>
      
      <div class="form-group">
        <label>密码</label>
        <input 
          v-model="password" 
          type="password" 
          placeholder="请输入密码" 
          class="input-field"
          @keyup.enter="isRegisterMode ? register() : login()"
        />
      </div>
      
      <div v-if="isRegisterMode" class="form-group">
        <label>确认密码</label>
        <input 
          v-model="confirmPassword" 
          type="password" 
          placeholder="请再次输入密码" 
          class="input-field"
          @keyup.enter="register()"
        />
      </div>
      
      <div v-if="errorMessage" class="error-message">
        {{ errorMessage }}
      </div>
      
      <div v-if="!isRegisterMode" class="admin-option">
        <label class="checkbox-label">
          <input type="checkbox" v-model="isAdminMode">
          <span>🛡️ 管理员登录</span>
        </label>
      </div>
      
      <button 
        @click="isRegisterMode ? register() : login()" 
        class="submit-btn"
      >
        {{ isRegisterMode ? '注册' : (isAdminMode ? '管理员登录' : '登录') }}
      </button>
      
      <div class="toggle-mode">
        <span>{{ isRegisterMode ? '已有账号？' : '还没有账号？' }}</span>
        <a @click="toggleMode" class="toggle-link">
          {{ isRegisterMode ? '去登录' : '去注册' }}
        </a>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-container {
  width: 100%;
  height: 100vh;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  background: url('/tokyo-bg.jpg') center/cover no-repeat fixed;
  background-size: cover;
  background-attachment: fixed;
  background-position: center;
  background-repeat: no-repeat;
  margin: 0;
  padding: 0;
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
}

.login-container::before {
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
  pointer-events: none;
}

.login-container > * {
  position: relative;
  z-index: 1;
}

.title-wrapper {
  text-align: center;
  margin-bottom: 40px;
  animation: fadeInDown 0.8s ease-out;
}

.main-title {
  font-size: 2.5rem;
  font-weight: 700;
  color: #ffffff;
  margin: 0 0 10px 0;
  text-shadow: 2px 2px 4px rgba(0, 0, 0, 0.2);
  cursor: default;
  transition: transform 0.3s ease, text-shadow 0.3s ease;
}

.main-title:hover {
  transform: scale(1.05);
  text-shadow: 3px 3px 8px rgba(0, 0, 0, 0.3);
}

.subtitle {
  font-size: 1rem;
  color: rgba(255, 255, 255, 0.9);
  margin: 0;
  letter-spacing: 1px;
}

.login-box {
  background: rgba(255, 255, 255, 0.25);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.35);
  border-radius: 20px;
  padding: 40px 50px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3), inset 0 1px 1px rgba(255, 255, 255, 0.2);
  width: 100%;
  max-width: 420px;
  animation: fadeInUp 0.8s ease-out;
  transition: transform 0.3s ease, box-shadow 0.3s ease, background 0.3s ease;
}

.login-box:hover {
  transform: translateY(-5px);
  box-shadow: 0 25px 70px rgba(0, 0, 0, 0.4), inset 0 1px 1px rgba(255, 255, 255, 0.3);
  background: rgba(255, 255, 255, 0.3);
}

.form-title {
  text-align: center;
  color: #667eea;
  font-size: 1.8rem;
  margin: 0 0 30px 0;
  font-weight: 600;
  text-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.form-group {
  margin-bottom: 25px;
}

.form-group label {
  display: block;
  color: #333;
  font-weight: 500;
  margin-bottom: 8px;
  font-size: 0.95rem;
  text-shadow: 0 1px 1px rgba(255, 255, 255, 0.3);
}

.input-field {
  width: 100%;
  padding: 12px 15px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-radius: 10px;
  font-size: 1rem;
  transition: all 0.3s ease;
  box-sizing: border-box;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(10px);
}

.input-field:focus {
  outline: none;
  border-color: #667eea;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 0 10px rgba(102, 126, 234, 0.2);
}

.input-field:hover {
  border-color: #999;
}

.error-message {
  background: #fee;
  color: #c33;
  padding: 10px 15px;
  border-radius: 8px;
  margin-bottom: 20px;
  font-size: 0.9rem;
  border-left: 4px solid #c33;
  animation: shake 0.5s;
}

.admin-option {
  margin-bottom: 20px;
  text-align: center;
}

.checkbox-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: 14px;
  color: #666;
  transition: color 0.3s;
  user-select: none;
}

.checkbox-label:hover {
  color: #667eea;
}

.checkbox-label input[type="checkbox"] {
  width: 18px;
  height: 18px;
  cursor: pointer;
  accent-color: #667eea;
}

.submit-btn {
  width: 100%;
  padding: 14px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 10px;
  font-size: 1.1rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);
  margin-bottom: 20px;
}

.submit-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(102, 126, 234, 0.6);
}

.submit-btn:active {
  transform: translateY(0);
}

.toggle-mode {
  text-align: center;
  color: #666;
  font-size: 0.95rem;
}

.toggle-link {
  color: #667eea;
  cursor: pointer;
  font-weight: 600;
  margin-left: 5px;
  transition: color 0.3s ease;
}

.toggle-link:hover {
  color: #764ba2;
  text-decoration: underline;
}

@keyframes fadeInDown {
  from {
    opacity: 0;
    transform: translateY(-30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes shake {
  0%, 100% { transform: translateX(0); }
  25% { transform: translateX(-10px); }
  75% { transform: translateX(10px); }
}

@media (max-width: 600px) {
  .main-title {
    font-size: 1.8rem;
  }
  
  .login-box {
    padding: 30px 25px;
  }
}
</style>
