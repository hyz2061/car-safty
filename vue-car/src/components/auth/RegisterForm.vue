<template>
  <div class="form-container">
    <div class="form-header">
      <h2>创建企业账户</h2>
      <p>开启疲劳驾驶安全管理之旅</p>
    </div>

    <div class="tabs">
      <div class="tab active" @click="$emit('switch-to-login')">登录</div>
      <div class="tab">注册</div>
    </div>

    <el-form :model="form" :rules="rules" ref="registerForm" class="register-form">
      <div class="progress-steps">
        <div class="step" :class="{ active: currentStep === 1, completed: currentStep > 1 }" data-step="1">
          <div class="step-number">1</div>
          <div class="step-label">账户信息</div>
        </div>
        <div class="step" :class="{ active: currentStep === 2, completed: currentStep > 2 }" data-step="2">
          <div class="step-number">2</div>
          <div class="step-label">企业信息</div>
        </div>
        <div class="step" :class="{ active: currentStep === 3 }" data-step="3">
          <div class="step-number">3</div>
          <div class="step-label">完成注册</div>
        </div>
      </div>

      <!-- 步骤1: 账户信息 -->
      <div v-show="currentStep === 1" class="form-step">
        <el-form-item prop="email">
          <label for="register-email">企业邮箱</label>
          <el-input
            v-model="form.email"
            type="email"
            id="register-email"
            placeholder="请输入企业邮箱"
            class="form-control"
          />
        </el-form-item>

        <el-form-item prop="password">
          <label for="register-password">设置密码</label>
          <div class="password-field">
            <el-input
              v-model="form.password"
              :type="showPassword ? 'text' : 'password'"
              id="register-password"
              placeholder="请设置登录密码"
              class="form-control"
              @input="checkPasswordStrength"
            />
            <button type="button" class="toggle-password" @click="togglePasswordVisibility">
              <i :class="showPassword ? 'far fa-eye-slash' : 'far fa-eye'"></i>
            </button>
          </div>
          <div class="password-strength">
            <div class="password-strength-bar" :class="passwordStrengthClass"></div>
          </div>
          <div class="password-strength-text">{{ passwordStrengthText }}</div>
        </el-form-item>

        <el-form-item prop="confirmPassword">
          <label for="confirm-password">确认密码</label>
          <div class="password-field">
            <el-input
              v-model="form.confirmPassword"
              :type="showConfirmPassword ? 'text' : 'password'"
              id="confirm-password"
              placeholder="请再次输入密码"
              class="form-control"
            />
            <button type="button" class="toggle-password" @click="toggleConfirmPasswordVisibility">
              <i :class="showConfirmPassword ? 'far fa-eye-slash' : 'far fa-eye'"></i>
            </button>
          </div>
        </el-form-item>

        <div class="form-navigation">
          <div></div>
          <el-button type="primary" @click="nextStep">下一步</el-button>
        </div>
      </div>

      <!-- 步骤2: 企业信息 -->
      <div v-show="currentStep === 2" class="form-step">
        <el-form-item prop="companyName">
          <label for="company-name">企业名称</label>
          <el-input
            v-model="form.companyName"
            id="company-name"
            placeholder="请输入企业全称"
            class="form-control"
          />
        </el-form-item>

        <el-form-item prop="industry">
          <label for="industry">所属行业</label>
          <el-select
            v-model="form.industry"
            id="industry"
            placeholder="请选择行业"
            class="form-control"
          >
            <el-option label="物流运输" value="logistics" />
            <el-option label="客运服务" value="passenger" />
            <el-option label="建筑工程" value="construction" />
            <el-option label="矿山开采" value="mining" />
            <el-option label="其他行业" value="other" />
          </el-select>
        </el-form-item>

        <el-form-item prop="employeeCount">
          <label for="employee-count">驾驶员数量</label>
          <el-select
            v-model="form.employeeCount"
            id="employee-count"
            placeholder="请选择驾驶员数量"
            class="form-control"
          >
            <el-option label="1-10人" value="1-10" />
            <el-option label="11-50人" value="11-50" />
            <el-option label="51-100人" value="51-100" />
            <el-option label="101-500人" value="101-500" />
            <el-option label="500人以上" value="500+" />
          </el-select>
        </el-form-item>

        <el-form-item prop="contactPerson">
          <label for="contact-person">联系人姓名</label>
          <el-input
            v-model="form.contactPerson"
            id="contact-person"
            placeholder="请输入联系人姓名"
            class="form-control"
          />
        </el-form-item>

        <el-form-item prop="contactPhone">
          <label for="contact-phone">联系电话</label>
          <el-input
            v-model="form.contactPhone"
            type="tel"
            id="contact-phone"
            placeholder="请输入联系电话"
            class="form-control"
          />
        </el-form-item>

        <div class="form-navigation">
          <el-button type="secondary" @click="prevStep">上一步</el-button>
          <el-button type="primary" @click="nextStep">下一步</el-button>
        </div>
      </div>

      <!-- 步骤3: 完成注册 -->
      <div v-show="currentStep === 3" class="form-step">
        <div class="alert alert-success">
          <i class="fas fa-check-circle"></i>
          <div>账户信息验证成功！</div>
        </div>

        <div class="terms-container">
          <h3>服务条款和隐私政策</h3>
          <p>欢迎使用疲劳驾驶管理系统企业版。在注册前，请仔细阅读以下条款：</p>
          <p>1. 您承诺提供真实、准确的企业信息，并对其真实性负责。</p>
          <p>2. 我们将根据相关法律法规保护您的数据安全，不会将您的数据用于非法用途。</p>
          <p>3. 您应妥善保管账户信息，不得将其转让或出借给他人使用。</p>
          <p>4. 您理解并同意，系统监测数据将用于改善驾驶安全，但不对因驾驶员个人行为导致的任何事故承担责任。</p>
          <p>5. 我们保留根据法律法规变化或业务调整需要修改本条款的权利，修改后的条款将在平台上公布。</p>
        </div>

        <el-form-item prop="agreeTerms">
          <div class="checkbox">
            <el-checkbox v-model="form.agreeTerms">
              我已阅读并同意 <a href="#" style="color: var(--accent);">服务条款</a> 和 <a href="#" style="color: var(--accent);">隐私政策</a>
            </el-checkbox>
          </div>
        </el-form-item>

        <div class="form-navigation">
          <el-button type="secondary" @click="prevStep">上一步</el-button>
          <el-button
            type="primary"
            :loading="loading"
            @click="handleRegister"
          >
            {{ loading ? '注册中...' : '完成注册' }}
          </el-button>
        </div>
      </div>

      <div class="register-link">
        已有账户？ <a href="#" @click.prevent="$emit('switch-to-login')">立即登录</a>
      </div>
    </el-form>
  </div>
</template>

<script lang="ts">
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'

export default {
  name: 'RegisterForm',
  emits: ['switch-to-login'],
  setup() {
    const router = useRouter()
    const store = useStore()
    const registerForm = ref(null)
    const loading = ref(false)
    const currentStep = ref(1)
    const showPassword = ref(false)
    const showConfirmPassword = ref(false)

    const form = reactive({
      email: '',
      password: '',
      confirmPassword: '',
      companyName: '',
      industry: '',
      employeeCount: '',
      contactPerson: '',
      contactPhone: '',
      agreeTerms: false
    })

    const passwordStrength = computed(() => {
      const password = form.password
      let score = 0
      let feedback = '密码强度'

      if (password.length >= 8) score++
      if (/[a-z]/.test(password)) score++
      if (/[A-Z]/.test(password)) score++
      if (/[0-9]/.test(password)) score++
      if (/[^a-zA-Z0-9]/.test(password)) score++

      if (score <= 2) {
        feedback = '密码强度：弱'
      } else if (score <= 4) {
        feedback = '密码强度：中等'
      } else {
        feedback = '密码强度：强'
      }

      return { score, feedback }
    })

    const passwordStrengthClass = computed(() => {
      const score = passwordStrength.value.score
      if (score <= 2) return 'strength-weak'
      if (score <= 4) return 'strength-medium'
      return 'strength-strong'
    })

    const passwordStrengthText = computed(() => passwordStrength.value.feedback)

    const rules = {
      email: [
        { required: true, message: '请输入企业邮箱', trigger: 'blur' },
        { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
      ],
      password: [
        { required: true, message: '请输入密码', trigger: 'blur' },
        { min: 8, message: '密码长度不能少于8位', trigger: 'blur' },
        {
          validator: (rule, value, callback) => {
            if (value && passwordStrength.value.score < 2) {
              callback(new Error('密码强度太弱，请包含字母、数字和特殊字符'))
            } else {
              callback()
            }
          },
          trigger: 'blur'
        }
      ],
      confirmPassword: [
        { required: true, message: '请确认密码', trigger: 'blur' },
        {
          validator: (rule, value, callback) => {
            if (value !== form.password) {
              callback(new Error('两次输入的密码不一致'))
            } else {
              callback()
            }
          },
          trigger: 'blur'
        }
      ],
      companyName: [
        { required: true, message: '请输入企业名称', trigger: 'blur' }
      ],
      industry: [
        { required: true, message: '请选择所属行业', trigger: 'change' }
      ],
      employeeCount: [
        { required: true, message: '请选择驾驶员数量', trigger: 'change' }
      ],
      contactPerson: [
        { required: true, message: '请输入联系人姓名', trigger: 'blur' }
      ],
      contactPhone: [
        { required: true, message: '请输入联系电话', trigger: 'blur' },
        {
          pattern: /^1[3-9]\d{9}$/,
          message: '请输入有效的手机号码',
          trigger: 'blur'
        }
      ],
      agreeTerms: [
        {
          validator: (rule, value, callback) => {
            if (!value) {
              callback(new Error('请同意服务条款和隐私政策'))
            } else {
              callback()
            }
          },
          trigger: 'change'
        }
      ]
    }

    const checkPasswordStrength = () => {
      // 密码强度检测已在computed属性中处理
    }

    const togglePasswordVisibility = () => {
      showPassword.value = !showPassword.value
    }

    const toggleConfirmPasswordVisibility = () => {
      showConfirmPassword.value = !showConfirmPassword.value
    }

    const validateStep = (step) => {
      if (!registerForm.value) return false

      let fieldsToValidate = []

      switch(step) {
        case 1:
          fieldsToValidate = ['email', 'password', 'confirmPassword']
          break
        case 2:
          fieldsToValidate = ['companyName', 'industry', 'employeeCount', 'contactPerson', 'contactPhone']
          break
        case 3:
          fieldsToValidate = ['agreeTerms']
          break
      }

      return new Promise((resolve) => {
        registerForm.value.validateField(fieldsToValidate, (valid) => {
          resolve(valid)
        })
      })
    }

    const nextStep = async () => {
      const isValid = await validateStep(currentStep.value)

      if (isValid) {
        if (currentStep.value < 3) {
          currentStep.value++
        }
      } else {
        ElMessage.error('请填写正确的信息')
      }
    }

    const prevStep = () => {
      if (currentStep.value > 1) {
        currentStep.value--
      }
    }

    const handleRegister = async () => {
      const isValid = await validateStep(3)

      if (isValid) {
        loading.value = true

        store.dispatch('register', form)
          .then(() => {
            ElMessage.success('注册成功！')
            router.push('/dashboard')
          })
          .catch(error => {
            ElMessage.error('注册失败：' + error.message)
          })
          .finally(() => {
            loading.value = false
          })
      } else {
        ElMessage.error('请同意服务条款和隐私政策')
      }
    }

    return {
      form,
      rules,
      registerForm,
      loading,
      currentStep,
      showPassword,
      showConfirmPassword,
      passwordStrengthClass,
      passwordStrengthText,
      checkPasswordStrength,
      togglePasswordVisibility,
      toggleConfirmPasswordVisibility,
      nextStep,
      prevStep,
      handleRegister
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

.register-form {
  width: 100%;
}

.progress-steps {
  display: flex;
  margin-bottom: 30px;
  justify-content: space-between;
  position: relative;
}

.progress-steps::before {
  content: '';
  position: absolute;
  top: 15px;
  left: 0;
  right: 0;
  height: 2px;
  background-color: #e2e8f0;
  z-index: 1;
}

.step {
  display: flex;
  flex-direction: column;
  align-items: center;
  position: relative;
  z-index: 2;
}

.step-number {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background-color: #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  margin-bottom: 8px;
  transition: all 0.3s ease;
}

.step.active .step-number {
  background-color: var(--primary);
  color: white;
}

.step.completed .step-number {
  background-color: var(--success);
  color: white;
}

.step-label {
  font-size: 12px;
  color: var(--gray);
}

.step.active .step-label {
  color: var(--primary);
  font-weight: 600;
}

.form-step {
  margin-bottom: 20px;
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

:deep(.el-select) {
  width: 100%;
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

.password-strength {
  margin-top: 8px;
  height: 5px;
  border-radius: 5px;
  background-color: #e2e8f0;
  overflow: hidden;
}

.password-strength-bar {
  height: 100%;
  width: 0;
  transition: all 0.3s ease;
}

.strength-weak {
  background-color: var(--danger);
  width: 33%;
}

.strength-medium {
  background-color: var(--warning);
  width: 66%;
}

.strength-strong {
  background-color: var(--success);
  width: 100%;
}

.password-strength-text {
  font-size: 12px;
  margin-top: 5px;
  color: var(--gray);
}

.alert {
  padding: 12px 15px;
  border-radius: var(--radius);
  margin-bottom: 20px;
  display: flex;
  align-items: center;
}

.alert-success {
  background-color: rgba(16, 185, 129, 0.1);
  border-left: 4px solid var(--success);
  color: var(--dark);
}

.alert i {
  margin-right: 10px;
  font-size: 18px;
}

.terms-container {
  max-height: 200px;
  overflow-y: auto;
  border: 1px solid #e2e8f0;
  border-radius: var(--radius);
  padding: 15px;
  margin-bottom: 15px;
  background-color: #f8fafc;
}

.terms-container h3 {
  margin-bottom: 10px;
  font-size: 16px;
}

.terms-container p {
  font-size: 14px;
  line-height: 1.5;
  margin-bottom: 10px;
}

.checkbox {
  display: flex;
  align-items: center;
}

:deep(.el-checkbox) {
  margin-right: 8px;
}

.form-navigation {
  display: flex;
  justify-content: space-between;
  margin-top: 30px;
}

:deep(.el-button) {
  padding: 12px 24px;
  font-size: 14px;
  font-weight: 600;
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
</style>
