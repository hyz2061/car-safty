<template>
  <div class="top-header">
    <div class="breadcrumb">{{ currentMenuLabel }}</div>
    <div class="header-actions">
      <el-badge :value="notificationCount" class="item" :hidden="notificationCount === 0">
        <el-button circle @click="showNotifications">
          <el-icon><Bell /></el-icon>
        </el-button>
      </el-badge>
      <el-button type="primary" plain @click="exportReport">
        <el-icon><Document /></el-icon>
        导出今日报表
      </el-button>
    </div>
  </div>
</template>

<script lang="ts">
import { computed, ref } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import { Bell, Document } from '@element-plus/icons-vue'

export default {
  name: 'TopHeader',
  setup() {
    const store = useStore()
    const notificationCount = ref(3)

    const menuItems = [
      { id: 'dashboard', label: '数据分析看板' },
      { id: 'monitor', label: '全景监控中心' },
      { id: 'drivers', label: '车队与排班' },
      { id: 'settings', label: '系统设置' },
    ]

    const currentView = computed(() => store.state.currentView)
    const currentMenuLabel = computed(() => {
      return menuItems.find(item => item.id === currentView.value)?.label || '控制台'
    })

    const showNotifications = () => {
      ElMessage.info(`您有 ${notificationCount.value} 条新通知`)
      notificationCount.value = 0
    }

    const exportReport = () => {
      ElMessage.success('今日报表导出成功！')
    }

    return {
      currentMenuLabel,
      notificationCount,
      showNotifications,
      exportReport,
      Bell,
      Document
    }
  }
}
</script>

<style scoped>
.top-header {
  height: 60px;
  background: white;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 30px;
  border-bottom: 1px solid #e5e7eb;
  box-shadow: 0 1px 3px 0 rgba(0, 0, 0, 0.1);
}

.breadcrumb {
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 15px;
}

:deep(.el-badge__content) {
  background-color: #ef4444;
}
</style>
