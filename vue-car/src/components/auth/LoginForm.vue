<template>
  <div class="form-container">
    <div class="form-header">
      <h2>企业账户登录</h2>
      <p>安全访问您的疲劳驾驶管理平台</p>
    </div>

    <div class="tabs">
      <div class="tab" @click="$emit('switch-to-register')">注册</div>
      <div class="tab active">登录</div>
    </div>

    <el-form :model="form" :rules="rules" ref="loginForm" class="login-form">
      <el-form-item prop="email">
        <label for="login-email">企业邮箱</label>
        <el-input
          v-model="form.email"
          type="email"
          id="login-email"
          placeholder="请输入企业邮箱"
          class="form-control"
        />
      </el-form-item>

      <el-form-item prop="password">
        <label for="login-password">密码</label>
        <div class="password-field">
          <el-input
            v-model="form.password"
            :type="showPassword ? 'text' : 'password'"
            id="login-password"
            placeholder="请输入密码"
            class="form-control"
          />
          <button type="button" class="toggle-password" @click="togglePasswordVisibility">
            <i :class="showPassword ? 'far fa-eye-slash' : 'far fa-eye'"></i>
          </button>
        </div>
      </el-form-item>

      <div class="remember-forgot">
        <div class="checkbox">
          <el-checkbox v-model="form.remember">记住我</el-checkbox>
        </div>
        <a href="#" class="forgot-link">忘记密码？</a>
      </div>

      <el-button
        type="primary"
        class="btn btn-primary"
        :loading="loading"
        @click="handleLogin"
      >
        {{ loading ? '登录中...' : '登录' }}
      </el-button>

      <div class="divider">
        <span>或使用以下方式登录</span>
      </div>

      <div class="social-login">
        <button type="button" class="social-btn">
          <i class="fab fa-weixin"></i>
        </button>
        <button type="button" class="social-btn">
          <i class="fab fa-qq"></i>
        </button>
        <button type="button" class="social-btn">
          <i class="fab fa-weibo"></i>
        </button>
      </div>

      <div class="register-link">
        还没有账户？ <a href="#" @click.prevent="$emit('switch-to-register')">立即注册</a>
      </div>
    </el-form>

    <div class="footer">
      <p>© 2023 疲劳驾驶管理系统 企业版 | 保障驾驶安全，我们一直在努力</p>
    </div>
  </div>
</template>

<script lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'

export default {
  name: 'LoginForm',
  emits: ['switch-to-register'],
  setup() {
    const router = useRouter()
    const store = useStore()
    const loginForm = ref(null)
    const loading = ref(false)
    const showPassword = ref(false)

    const form = reactive({
      email: '',
      password: '',
      remember: false
    })

    const rules = {
      email: [
        { required: true, message: '请输入企业邮箱', trigger: 'blur' },
        { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
      ],
      password: [
        { required: true, message: '请输入密码', trigger: 'blur' },
        { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
      ]
    }

    const togglePasswordVisibility = () => {
      showPassword.value = !showPassword.value
    }

    const handleLogin = () => {
      if (!loginForm.value) return

      loginForm.value.validate((valid) => {
        if (valid) {
          loading.value = true

          store.dispatch('login', form)
            .then(() => {
              ElMessage.success('登录成功！')
              router.push('/dashboard')
            })
            .catch(error => {
              ElMessage.error('登录失败：' + error.message)
            })
            .finally(() => {
              loading.value = false
            })
        } else {
          ElMessage.error('请填写正确的登录信息')
        }
      })
    }

    return {
      form,
      rules,
      loginForm,
      loading,
      showPassword,
      togglePasswordVisibility,
      handleLogin
    }
  }
}
</script>

<style scoped>
.form-container {
  max-width: 400px;
  width: 100%;
  margin: 0 auto;
}

.form-header {
  text-align: center;
  margin-bottom: 30px;
}

.form-header h2 {
  color: var(--primary);
  font-size: 28px;
  margin-bottom: 10px;
}

.form-header p {
  color: var(--gray);
}

.tabs {
  display: flex;
  margin-bottom: 30px;
  border-bottom: 1px solid #e2e8f0;
}

.tab {
  padding: 12px 20px;
  cursor: pointer;
  font-weight: 600;
  color: var(--gray);
  transition: all 0.3s ease;
  border-bottom: 3px solid transparent;
  flex: 1;
  text-align: center;
}

.tab.active {
  color: var(--primary);
  border-bottom: 3px solid var(--secondary);
}

.login-form {
  width: 100%;
}

:deep(.el-form-item) {
  margin-bottom: 20px;
}

:deep(.el-form-item__label) {
  display: block;
  margin-bottom: 8px;
  font-weight: 600;
  color: var(--dark);
}

:deep(.el-input) {
  width: 100%;
}

:deep(.el-input__inner) {
  width: 100%;
  padding: 12px 15px;
  border: 1px solid #cbd5e1;
  border-radius: var(--radius);
  font-size: 16px;
  transition: all 0.3s ease;
}

:deep(.el-input__inner:focus) {
  outline: none;
  border-color: var(--accent);
  box-shadow: 0 0 0 3px rgba(14, 165, 233, 0.2);
}

.password-field {
  position: relative;
}

.toggle-password {
  position: absolute;
  right: 15px;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  color: var(--gray);
  cursor: pointer;
  z-index: 10;
}

.remember-forgot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.checkbox {
  display: flex;
  align-items: center;
}

:deep(.el-checkbox) {
  margin-right: 8px;
}

.forgot-link {
  color: var(--accent);
  text-decoration: none;
  font-weight: 500;
}

.btn {
  display: block;
  width: 100%;
  padding: 14px;
  border: none;
  border-radius: var(--radius);
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
}

.btn-primary {
  background-color: var(--primary);
  color: white;
  border: none;
}

.btn-primary:hover {
  background-color: var(--primary-light);
}

:deep(.el-button) {
  width: 100%;
  padding: 14px;
  font-size: 16px;
  font-weight: 600;
}

.divider {
  text-align: center;
  margin: 25px 0;
  position: relative;
  color: var(--gray);
}

.divider::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 0;
  right: 0;
  height: 1px;
  background: #e2e8f0;
}

.divider span {
  background: var(--light);
  padding: 0 15px;
  position: relative;
}

.social-login {
  display: flex;
  justify-content: center;
  gap: 15px;
  margin-bottom: 25px;
}

.social-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 50px;
  height: 50px;
  border-radius: 50%;
  background: white;
  border: 1px solid #e2e8f0;
  color: var(--gray);
  font-size: 18px;
  cursor: pointer;
  transition: all 0.3s ease;
}

.social-btn:hover {
  background: var(--primary);
  color: white;
}

.register-link {
  text-align: center;
  margin-top: 25px;
  color: var(--gray);
}

.register-link a {
  color: var(--accent);
  text-decoration: none;
  font-weight: 600;
}

.footer {
  margin-top: 30px;
  text-align: center;
  color: var(--gray);
  font-size: 14px;
}
</style>
