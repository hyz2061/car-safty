<template>
  <div class="sidebar">
    <div class="logo-area">
      <div class="logo-icon">🛡️</div>
      <div class="logo-text">智驾护航<span class="sub">企业版</span></div>
    </div>

    <div class="menu">
      <div
        v-for="item in menuItems"
        :key="item.id"
        class="menu-item"
        :class="{ active: currentView === item.id }"
        @click="setCurrentView(item.id)"
      >
        <component :is="item.icon" class="menu-icon" />
        <span>{{ item.label }}</span>
      </div>
    </div>

    <div class="user-profile">
      <div class="avatar">{{ userInitials }}</div>
      <div class="info">
        <div class="name">{{ userName }}</div>
        <div class="role">{{ userRole }}</div>
      </div>
      <el-button
        class="logout-btn"
        type="text"
        @click="handleLogout"
      >
        <el-icon><SwitchButton /></el-icon>
      </el-button>
    </div>
  </div>
</template>

<script lang="ts">
import { computed } from 'vue'
import { useStore } from 'vuex'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import {
  Monitor,
  DataLine,
  User,
  Setting,
  SwitchButton
} from '@element-plus/icons-vue'

export default {
  name: 'DashboardSidebar',
  setup() {
    const store = useStore()
    const router = useRouter()

    const menuItems = [
      { id: 'dashboard', label: '数据分析看板', icon: DataLine },
      { id: 'monitor', label: '全景监控中心', icon: Monitor },
      { id: 'drivers', label: '车队与排班', icon: User },
      { id: 'settings', label: '系统设置', icon: Setting },
    ]

    const currentView = computed(() => store.state.currentView)
    const user = computed(() => store.state.user)

    const userInitials = computed(() => {
      if (!user.value?.name) return 'A'
      return user.value.name.charAt(0)
    })

    const userName = computed(() => user.value?.name || '管理员')
    const userRole = computed(() => user.value?.company || '运输企业')

    const setCurrentView = (view) => {
      store.commit('SET_CURRENT_VIEW', view)
    }

    const handleLogout = async () => {
      try {
        await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning',
        })
        store.dispatch('logout')
        router.push('/auth')
      } catch {
        // 用户取消操作
      }
    }

    return {
      menuItems,
      currentView,
      userInitials,
      userName,
      userRole,
      setCurrentView,
      handleLogout,
      SwitchButton
    }
  }
}
</script>

<style scoped>
.sidebar {
  width: 240px;
  background-color: #1f2937;
  color: white;
  display: flex;
  flex-direction: column;
}

.logo-area {
  padding: 30px 20px;
  display: flex;
  align-items: center;
  gap: 10px;
  border-bottom: 1px solid #374151;
}

.logo-icon {
  font-size: 24px;
}

.logo-text {
  font-size: 18px;
  font-weight: bold;
}

.logo-text .sub {
  font-size: 10px;
  background: #3b82f6;
  padding: 2px 5px;
  border-radius: 4px;
  margin-left: 5px;
}

.menu {
  flex: 1;
  padding: 20px 0;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 15px 25px;
  cursor: pointer;
  transition: all 0.3s;
  color: #9ca3af;
}

.menu-item:hover,
.menu-item.active {
  background-color: #111827;
  color: white;
  border-left: 4px solid #3b82f6;
}

.menu-icon {
  width: 18px;
  height: 18px;
}

.user-profile {
  padding: 20px;
  border-top: 1px solid #374151;
  display: flex;
  align-items: center;
  gap: 10px;
  position: relative;
}

.avatar {
  width: 40px;
  height: 40px;
  background: #3b82f6;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
}

.info {
  flex: 1;
}

.name {
  font-size: 14px;
  font-weight: bold;
}

.role {
  font-size: 12px;
  color: #9ca3af;
}

.logout-btn {
  color: #9ca3af;
  padding: 5px;
}

.logout-btn:hover {
  color: white;
  background-color: rgba(239, 68, 68, 0.1);
}
</style>
