<template>
  <div class="login-container">
    <div class="bg-grid"></div>
    <div class="bg-glow"></div>

    <div class="login-content">
      <div class="brand-header">
        <div class="logo-box">
          <el-icon><Monitor /></el-icon>
        </div>
        <h1 class="app-name">PANDA-X <span class="tag">Enterprise</span></h1>
        <p class="sub-text">新一代智驾安全防御平台</p>
      </div>

      <div class="login-card">
        <div class="card-header">
          <h2 class="title">账号登录</h2>
          <span class="greeting">{{ greeting }}，欢迎回来</span>
        </div>

        <el-form
          :model="form"
          :rules="rules"
          ref="formRef"
          size="large"
          class="login-form"
        >
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入账号 / 手机号"
              :prefix-icon="User"
              autocomplete="off"
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              show-password
              :prefix-icon="Lock"
              autocomplete="off"
              @keyup.enter="onSubmit"
            />
          </el-form-item>

          <div class="form-options">
            <el-checkbox v-model="form.remember">记住我</el-checkbox>
            <a href="javascript:;" class="forgot-pwd">忘记密码?</a>
          </div>

          <el-form-item>
            <el-button
              type="primary"
              class="submit-btn"
              :loading="loading"
              @click="onSubmit"
            >
              登 录
            </el-button>
          </el-form-item>

          <div class="login-footer">
            <div class="divider"><span>其他方式登录</span></div>
            <div class="social-login">
              <div class="icon-btn wechat"><i class="iconfont icon-wechat"></i></div>
              <div class="icon-btn dingtalk"><i class="iconfont icon-dingtalk"></i></div>
            </div>
            <div class="register-row">
              还没有账号？ <router-link to="/register" class="link">立即注册企业账号</router-link>
            </div>
          </div>
        </el-form>
      </div>
    </div>

    <div class="copyright">© 2024 PANDA-X Security System. All Rights Reserved.</div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, type FormInstance } from 'element-plus';
import { User, Lock, Monitor } from '@element-plus/icons-vue';

const router = useRouter();
const formRef = ref<FormInstance>();
const loading = ref(false);

const form = ref({
  username: '',
  password: '',
  remember: true
});

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
};

// 根据时间生成问候语
const greeting = computed(() => {
  const hour = new Date().getHours();
  if (hour < 6) return '夜深了';
  if (hour < 12) return '上午好';
  if (hour < 14) return '中午好';
  if (hour < 18) return '下午好';
  return '晚上好';
});

const onSubmit = () => {
  if (!formRef.value) return;

  formRef.value.validate((valid) => {
    if (!valid) return;

    loading.value = true;

    // 模拟登录请求
    setTimeout(() => {
      loading.value = false;

      // 1. 存储 Token (实际项目中应从接口获取)
      localStorage.setItem('auth_token', 'demo-token-pandax');

      // 2. 存储用户信息 (可选)
      localStorage.setItem('user_info', JSON.stringify({ name: form.value.username, role: 'admin' }));

      ElMessage.success('登录成功，正在进入系统...');

      // 3. 路由跳转 - 默认进入 About 页面
      const redirect = (router.currentRoute.value.query.redirect as string) || '/about';
      router.push(redirect);
    }, 1000);
  });
};
</script>

<style scoped>
/* --- 配色变量 (与注册页保持一致) --- */
:root {
  --primary-color: #1677ff;
  --bg-dark: #0b1120;
  --text-white: #ffffff;
}

/* 容器布局 */
.login-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background-color: #0b1120;
  position: relative;
  overflow: hidden;
  font-family: 'PingFang SC', sans-serif;
  color: #fff;
}

/* 背景特效 */
.bg-grid {
  position: absolute;
  top: 0; left: 0; width: 100%; height: 100%;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.03) 1px, transparent 1px);
  background-size: 30px 30px;
  z-index: 0;
}
.bg-glow {
  position: absolute;
  top: 50%; left: 50%;
  transform: translate(-50%, -50%);
  width: 800px; height: 800px;
  background: radial-gradient(circle, rgba(22, 119, 255, 0.12), transparent 70%);
  z-index: 0;
  pointer-events: none;
}

/* 内容区域 */
.login-content {
  position: relative;
  z-index: 10;
  width: 100%;
  max-width: 420px;
  padding: 20px;
}

/* 品牌头部 */
.brand-header { text-align: center; margin-bottom: 30px; }
.logo-box {
  width: 60px; height: 60px;
  background: linear-gradient(135deg, #1677ff, #0050b3);
  border-radius: 14px;
  display: flex; align-items: center; justify-content: center;
  font-size: 34px; color: #fff;
  margin: 0 auto 15px;
  box-shadow: 0 4px 20px rgba(22, 119, 255, 0.5);
}
.app-name { font-size: 28px; font-weight: 800; letter-spacing: 1px; margin: 0; }
.app-name .tag {
  font-size: 12px; background: rgba(255, 255, 255, 0.1); padding: 2px 6px;
  border-radius: 4px; font-weight: normal; vertical-align: middle; border: 1px solid rgba(255, 255, 255, 0.2);
}
.sub-text { color: rgba(255, 255, 255, 0.6); font-size: 14px; margin-top: 8px; }

/* 登录卡片 */
.login-card {
  background: rgba(25, 35, 55, 0.6);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 16px;
  padding: 40px 35px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.3);
}

.card-header { margin-bottom: 30px; }
.card-header .title { font-size: 22px; font-weight: 600; margin: 0 0 5px; color: #fff; }
.card-header .greeting { font-size: 13px; color: rgba(255, 255, 255, 0.6); }

/* 表单样式定制 */
:deep(.el-input__wrapper) {
  background-color: rgba(0, 0, 0, 0.2) !important;
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.1) inset !important;
  color: #fff;
  border-radius: 8px;
  padding: 10px 15px;
}
:deep(.el-input__inner) { color: #fff; height: auto; }
:deep(.el-input__wrapper.is-focus) { box-shadow: 0 0 0 1px #1677ff inset !important; }
:deep(.el-input__prefix-inner) { color: rgba(255,255,255,0.5); font-size: 18px; }

.form-options {
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px;
}
:deep(.el-checkbox__label) { color: rgba(255, 255, 255, 0.7); }
:deep(.el-checkbox__inner) { background-color: transparent; border-color: rgba(255,255,255,0.3); }
:deep(.el-checkbox__input.is-checked .el-checkbox__inner) { background-color: #1677ff; border-color: #1677ff; }
.forgot-pwd { font-size: 13px; color: #1677ff; text-decoration: none; }
.forgot-pwd:hover { color: #69b1ff; }

/* 登录按钮 */
.submit-btn {
  width: 100%; height: 48px; font-size: 16px; border-radius: 8px;
  background: linear-gradient(90deg, #1677ff, #409eff);
  border: none; font-weight: 600; letter-spacing: 2px;
  box-shadow: 0 4px 15px rgba(22, 119, 255, 0.3);
  transition: all 0.3s;
}
.submit-btn:hover { transform: translateY(-1px); box-shadow: 0 6px 20px rgba(22, 119, 255, 0.4); }

/* 底部功能区 */
.login-footer { margin-top: 30px; text-align: center; }
.divider {
  position: relative; text-align: center; margin-bottom: 20px;
}
.divider::before {
  content: ""; position: absolute; left: 0; top: 50%; width: 100%; height: 1px;
  background: linear-gradient(90deg, transparent, rgba(255,255,255,0.1), transparent);
}
.divider span {
  position: relative; background: #0e1624; padding: 0 10px; color: rgba(255,255,255,0.4); font-size: 12px;
}

.social-login { display: flex; justify-content: center; gap: 20px; margin-bottom: 25px; }
.icon-btn {
  width: 40px; height: 40px; border-radius: 50%;
  background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1);
  display: flex; align-items: center; justify-content: center;
  cursor: pointer; transition: all 0.3s;
}
/* 模拟图标颜色（如果有iconfont可以显示，没有则显示圆圈） */
.icon-btn:hover { background: rgba(255,255,255,0.1); transform: scale(1.1); }
.wechat:hover { color: #07c160; border-color: #07c160; }
.dingtalk:hover { color: #0089ff; border-color: #0089ff; }

.register-row { font-size: 14px; color: rgba(255,255,255,0.6); }
.link { color: #1677ff; text-decoration: none; font-weight: 500; margin-left: 5px; }
.link:hover { text-decoration: underline; color: #409eff; }

.copyright {
  position: absolute; bottom: 20px; color: rgba(255, 255, 255, 0.3); font-size: 12px;
}
</style>
