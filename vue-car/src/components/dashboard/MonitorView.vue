<template>
  <div class="monitor-view">
    <div class="view-header">
      <h2>全景监控中心</h2>
      <div class="view-actions">
        <el-button type="primary" @click="refreshAll">
          <el-icon><Refresh /></el-icon>
          刷新所有
        </el-button>
        <el-button @click="toggleAutoRefresh" :type="autoRefresh ? 'primary' : ''">
          {{ autoRefresh ? '停止自动刷新' : '开启自动刷新' }}
        </el-button>
      </div>
    </div>

    <div class="monitor-grid">
      <div
        class="monitor-card"
        v-for="vehicle in vehicles"
        :key="vehicle.id"
        :class="{ 'warning': vehicle.risk === '高', 'offline': vehicle.status === 'offline' }"
      >
        <div class="car-header">
          <span class="plate">{{ vehicle.plate }}</span>
          <span class="driver">{{ vehicle.driver }}</span>
          <span class="status-dot" :class="vehicle.status"></span>
        </div>

        <div class="video-window">
          <div v-if="vehicle.isStreaming" class="live-feed-box">
            <img v-if="latestFrame" :src="latestFrame" class="real-video" />
            <div v-else class="loading-feed">
              <el-icon class="loading-icon"><Loading /></el-icon>
              <p>等待视频信号...</p>
            </div>

            <div class="overlay-data">
              <div class="data-row">
                <span class="label">PERCLOS:</span>
                <span class="val" :class="{ 'danger': latestPerclos > 30 }">
                  {{ latestPerclos }}%
                </span>
              </div>
              <div class="data-row">
                <span class="label">状态:</span>
                <span class="val">{{ latestStatus }}</span>
              </div>
              <div class="data-row">
                <span class="label">车速:</span>
                <span class="val">{{ latestSpeed }} km/h</span>
              </div>
            </div>
          </div>

          <div v-else class="offline-placeholder">
            <el-icon class="icon"><VideoCamera /></el-icon>
            <p>{{ vehicle.status === 'offline' ? '信号未接入' : '点击开启监控' }}</p>
          </div>
        </div>

        <div class="car-footer">
          <div class="risk-level">
            风险等级:
            <span :style="{ color: getRiskColor(vehicle.risk) }">
              {{ vehicle.risk }}
              <el-icon v-if="vehicle.risk === '高'"><Warning /></el-icon>
            </span>
          </div>
          <div class="car-actions">
            <el-button
              size="small"
              :type="vehicle.isStreaming ? 'danger' : 'primary'"
              @click="toggleStream(vehicle)"
              :loading="vehicle.loading"
            >
              {{ vehicle.isStreaming ? '关闭监控' : '查看实时画面' }}
            </el-button>
            <el-button size="small" @click="showVehicleDetails(vehicle)">
              详情
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 车辆详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="`车辆详情 - ${selectedVehicle?.plate}`"
      width="600px"
    >
      <div v-if="selectedVehicle" class="vehicle-details">
        <div class="detail-row">
          <span class="label">车牌号码:</span>
          <span>{{ selectedVehicle.plate }}</span>
        </div>
        <div class="detail-row">
          <span class="label">驾驶员:</span>
          <span>{{ selectedVehicle.driver }}</span>
        </div>
        <div class="detail-row">
          <span class="label">当前状态:</span>
          <el-tag :type="getStatusType(selectedVehicle.status)">
            {{ getStatusText(selectedVehicle.status) }}
          </el-tag>
        </div>
        <div class="detail-row">
          <span class="label">风险等级:</span>
          <el-tag :type="getRiskType(selectedVehicle.risk)">
            {{ selectedVehicle.risk }}
          </el-tag>
        </div>
        <div class="detail-row">
          <span class="label">最后上报时间:</span>
          <span>{{ formatTime(selectedVehicle.lastReport) }}</span>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="sendAlert(selectedVehicle)">
          发送提醒
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useStore } from 'vuex'
import { ElMessage } from 'element-plus'
import {
  Refresh,
  VideoCamera,
  Warning,
  Loading
} from '@element-plus/icons-vue'

export default {
  name: 'MonitorView',
  setup() {
    const store = useStore()
    const autoRefresh = ref(false)
    const detailDialogVisible = ref(false)
    const selectedVehicle = ref(null)
    const latestFrame = ref('')
    const latestPerclos = ref(15)
    const latestStatus = ref('正常')
    const latestSpeed = ref(75)

    const vehicles = computed(() => store.state.vehicles)

    let refreshInterval = null

    const toggleAutoRefresh = () => {
      autoRefresh.value = !autoRefresh.value
      if (autoRefresh.value) {
        refreshInterval = setInterval(refreshAll, 5000)
      } else {
        clearInterval(refreshInterval)
      }
    }

    const refreshAll = () => {
      ElMessage.info('正在刷新监控数据...')
      // 在实际项目中，这里会调用API获取最新数据
    }

    const toggleStream = (vehicle) => {
      vehicle.loading = true
      setTimeout(() => {
        vehicle.isStreaming = !vehicle.isStreaming
        vehicle.loading = false

        if (vehicle.isStreaming) {
          ElMessage.success(`已开启 ${vehicle.plate} 的实时监控`)
          // 模拟接收视频流数据
          simulateVideoStream()
        } else {
          ElMessage.info(`已关闭 ${vehicle.plate} 的实时监控`)
        }
      }, 1000)
    }

    const simulateVideoStream = () => {
      // 模拟视频流数据更新
      setInterval(() => {
        if (vehicles.value.some(v => v.isStreaming)) {
          latestPerclos.value = Math.floor(Math.random() * 50)
          latestSpeed.value = 60 + Math.floor(Math.random() * 40)
          latestStatus.value = latestPerclos.value > 30 ? '疲劳预警' : '正常'
        }
      }, 3000)
    }

    const showVehicleDetails = (vehicle) => {
      selectedVehicle.value = {
        ...vehicle,
        lastReport: new Date()
      }
      detailDialogVisible.value = true
    }

    const sendAlert = (vehicle) => {
      ElMessage.warning(`已向 ${vehicle.driver} (${vehicle.plate}) 发送安全提醒`)
      detailDialogVisible.value = false
    }

    const getRiskColor = (risk) => {
      const colors = {
        '高': '#ef4444',
        '中': '#e6a23c',
        '低': '#10b981',
        '无': '#6b7280'
      }
      return colors[risk] || '#6b7280'
    }

    const getStatusType = (status) => {
      const types = {
        'online': 'success',
        'warning': 'warning',
        'offline': 'info'
      }
      return types[status] || 'info'
    }

    const getStatusText = (status) => {
      const texts = {
        'online': '在线',
        'warning': '预警',
        'offline': '离线'
      }
      return texts[status] || '未知'
    }

    const getRiskType = (risk) => {
      const types = {
        '高': 'danger',
        '中': 'warning',
        '低': 'success',
        '无': 'info'
      }
      return types[risk] || 'info'
    }

    const formatTime = (date) => {
      if (!date) return '--'
      return date.toLocaleTimeString()
    }

    onMounted(() => {
      simulateVideoStream()
    })

    onUnmounted(() => {
      if (refreshInterval) {
        clearInterval(refreshInterval)
      }
    })

    return {
      vehicles,
      autoRefresh,
      detailDialogVisible,
      selectedVehicle,
      latestFrame,
      latestPerclos,
      latestStatus,
      latestSpeed,
      toggleAutoRefresh,
      refreshAll,
      toggleStream,
      showVehicleDetails,
      sendAlert,
      getRiskColor,
      getStatusType,
      getStatusText,
      getRiskType,
      formatTime,
      Refresh,
      VideoCamera,
      Warning,
      Loading
    }
  }
}
</script>

<style scoped>
.monitor-view {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.view-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.view-header h2 {
  color: #1f2937;
  font-size: 24px;
}

.view-actions {
  display: flex;
  gap: 10px;
}

.monitor-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 20px;
  flex: 1;
}

.monitor-card {
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
  border: 1px solid #e5e7eb;
  transition: all 0.3s ease;
}

.monitor-card:hover {
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
  transform: translateY(-2px);
}

.monitor-card.warning {
  border-left: 4px solid #ef4444;
}

.monitor-card.offline {
  opacity: 0.7;
}

.car-header {
  padding: 15px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #f9fafb;
  border-bottom: 1px solid #e5e7eb;
}

.plate {
  font-weight: bold;
  font-size: 16px;
}

.driver {
  color: #6b7280;
  font-size: 14px;
}

.status-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.status-dot.online {
  background: #10b981;
}

.status-dot.warning {
  background: #f59e0b;
  animation: pulse 1s infinite;
}

.status-dot.offline {
  background: #9ca3af;
}

.video-window {
  height: 200px;
  background: #1f2937;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.real-video {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.offline-placeholder {
  color: #9ca3af;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.offline-placeholder .icon {
  font-size: 48px;
}

.live-feed-box {
  width: 100%;
  height: 100%;
  position: relative;
}

.loading-feed {
  color: white;
  text-align: center;
  padding-top: 60px;
}

.loading-icon {
  font-size: 32px;
  margin-bottom: 10px;
  animation: spin 1s linear infinite;
}

.overlay-data {
  position: absolute;
  top: 10px;
  right: 10px;
  background: rgba(0, 0, 0, 0.7);
  color: white;
  padding: 8px 12px;
  border-radius: 6px;
  font-size: 12px;
  min-width: 120px;
}

.data-row {
  display: flex;
  justify-content: space-between;
  margin-bottom: 4px;
}

.data-row:last-child {
  margin-bottom: 0;
}

.label {
  color: #d1d5db;
}

.val {
  font-weight: bold;
}

.val.danger {
  color: #ef4444;
}

.car-footer {
  padding: 15px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.risk-level {
  font-size: 14px;
  color: #6b7280;
}

.risk-level span {
  font-weight: bold;
  display: flex;
  align-items: center;
  gap: 4px;
}

.car-actions {
  display: flex;
  gap: 8px;
}

.vehicle-details {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f3f4f6;
}

.detail-row:last-child {
  border-bottom: none;
}

.detail-row .label {
  font-weight: 600;
  color: #374151;
}

@keyframes pulse {
  0% { opacity: 1; }
  50% { opacity: 0.5; }
  100% { opacity: 1; }
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
</style>
