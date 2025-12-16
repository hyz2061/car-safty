<template>
  <div class="drivers-panel">
    <div class="panel-header">
      <h2>车队管理与智能排班</h2>
      <div class="header-actions">
        <el-button type="primary" @click="showAddDriverDialog">
          <el-icon><Plus /></el-icon>
          添加驾驶员
        </el-button>
        <el-button @click="exportDriverData">
          <el-icon><Download /></el-icon>
          导出数据
        </el-button>
      </div>
    </div>

    <div class="content-split">
      <!-- 左侧：驾驶员排行榜 -->
      <div class="rank-panel">
        <div class="section-header">
          <h3>🏆 驾驶员安全排行榜 (本周)</h3>
          <el-select v-model="rankPeriod" size="small" style="width: 100px">
            <el-option label="本周" value="week" />
            <el-option label="本月" value="month" />
            <el-option label="本季度" value="quarter" />
          </el-select>
        </div>

        <el-table
          :data="sortedDrivers"
          style="width: 100%"
          :row-class-name="tableRowClassName"
          v-loading="loading"
        >
          <el-table-column prop="rank" label="排名" width="60" />
          <el-table-column prop="name" label="姓名" width="100" />
          <el-table-column prop="score" label="安全分" sortable width="100">
            <template #default="scope">
              <el-tag :type="getScoreType(scope.row.score)">
                {{ scope.row.score }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="fatigueCount" label="疲劳次数" sortable />
          <el-table-column prop="driveHours" label="驾驶时长" sortable>
            <template #default="scope">
              {{ scope.row.driveHours }}小时
            </template>
          </el-table-column>
          <el-table-column prop="status" label="当前状态">
            <template #default="scope">
              <span class="status-badge" :class="scope.row.statusClass">
                {{ scope.row.status }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120">
            <template #default="scope">
              <el-button size="small" @click="viewDriverDetails(scope.row)">
                详情
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 右侧：智能排班建议 -->
      <div class="schedule-panel">
        <div class="section-header">
          <h3>🤖 AI 智能排班建议</h3>
          <el-button text type="primary" @click="refreshSuggestions">
            <el-icon><Refresh /></el-icon>
            刷新
          </el-button>
        </div>

        <div class="ai-suggestion-card">
          <div class="suggestion-header">
            <el-icon color="#E6A23C"><Warning /></el-icon>
            <span>检测到高风险疲劳</span>
          </div>
          <p>驾驶员 <strong>李四</strong> 连续驾驶超过 4 小时，且 PERCLOS 指数持续偏高。</p>
          <div class="action-box">
            <div class="action-title">系统建议：</div>
            <div class="schedule-change">
              <div class="old">李四 (14:00-18:00)</div>
              <div class="arrow">➜</div>
              <div class="new">强制休息 (20min)</div>
            </div>
            <div class="schedule-change">
              <div class="old">接替人选</div>
              <div class="arrow">➜</div>
              <div class="new good">王五 (安全分 98)</div>
            </div>
          </div>
          <div class="suggestion-actions">
            <el-button type="primary" class="full-btn" @click="applyScheduleChange">
              一键应用排班调整
            </el-button>
            <el-button @click="ignoreSuggestion">忽略建议</el-button>
          </div>
        </div>

        <div class="upcoming-schedule">
          <h4>📅 即将到来的排班</h4>
          <div class="schedule-list">
            <div v-for="schedule in upcomingSchedules" :key="schedule.id" class="schedule-item">
              <div class="schedule-time">{{ schedule.time }}</div>
              <div class="schedule-driver">{{ schedule.driver }}</div>
              <div class="schedule-route">{{ schedule.route }}</div>
              <el-tag size="small" :type="schedule.statusType">
                {{ schedule.status }}
              </el-tag>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 添加驾驶员对话框 -->
    <el-dialog
      v-model="addDriverDialogVisible"
      title="添加新驾驶员"
      width="500px"
    >
      <el-form :model="newDriverForm" :rules="driverRules" ref="driverFormRef">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="newDriverForm.name" placeholder="请输入驾驶员姓名" />
        </el-form-item>
        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="newDriverForm.phone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="驾驶证号" prop="license">
          <el-input v-model="newDriverForm.license" placeholder="请输入驾驶证号码" />
        </el-form-item>
        <el-form-item label="所属车辆" prop="vehicle">
          <el-select v-model="newDriverForm.vehicle" placeholder="请选择分配车辆" style="width: 100%">
            <el-option
              v-for="vehicle in availableVehicles"
              :key="vehicle.id"
              :label="`${vehicle.plate} - ${vehicle.type}`"
              :value="vehicle.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDriverDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitNewDriver" :loading="submitting">
          确认添加
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useStore } from 'vuex'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Download, Refresh, Warning } from '@element-plus/icons-vue'

export default {
  name: 'DriversPanel',
  setup() {
    const store = useStore()
    const rankPeriod = ref('week')
    const loading = ref(false)
    const addDriverDialogVisible = ref(false)
    const submitting = ref(false)
    const driverFormRef = ref(null)

    const drivers = computed(() => store.state.drivers)
    const vehicles = computed(() => store.state.vehicles)

    const sortedDrivers = computed(() => {
      return [...drivers.value].sort((a, b) => b.score - a.score).map((driver, index) => ({
        ...driver,
        rank: index + 1,
        driveHours: Math.floor(Math.random() * 40) + 20 // 模拟驾驶时长
      }))
    })

    const availableVehicles = computed(() => {
      return vehicles.value.map(vehicle => ({
        id: vehicle.id,
        plate: vehicle.plate,
        type: '货运卡车'
      }))
    })

    const newDriverForm = ref({
      name: '',
      phone: '',
      license: '',
      vehicle: ''
    })

    const driverRules = {
      name: [
        { required: true, message: '请输入驾驶员姓名', trigger: 'blur' }
      ],
      phone: [
        { required: true, message: '请输入联系电话', trigger: 'blur' },
        { pattern: /^1[3-9]\d{9}$/, message: '请输入有效的手机号码', trigger: 'blur' }
      ],
      license: [
        { required: true, message: '请输入驾驶证号码', trigger: 'blur' }
      ],
      vehicle: [
        { required: true, message: '请选择分配车辆', trigger: 'change' }
      ]
    }

    const upcomingSchedules = ref([
      {
        id: 1,
        time: '14:00-18:00',
        driver: '张三',
        route: '北京 → 天津',
        status: '已安排',
        statusType: 'success'
      },
      {
        id: 2,
        time: '15:30-19:30',
        driver: '王五',
        route: '北京 → 石家庄',
        status: '待确认',
        statusType: 'warning'
      },
      {
        id: 3,
        time: '18:00-22:00',
        driver: '赵六',
        route: '天津 → 北京',
        status: '已安排',
        statusType: 'success'
      }
    ])

    const tableRowClassName = ({ row }) => {
      if (row.score < 80) return 'warning-row'
      return ''
    }

    const getScoreType = (score) => {
      if (score > 90) return 'success'
      if (score < 80) return 'danger'
      return 'warning'
    }

    const viewDriverDetails = (driver) => {
      ElMessage.info(`查看驾驶员 ${driver.name} 的详细信息`)
    }

    const showAddDriverDialog = () => {
      addDriverDialogVisible.value = true
    }

    const submitNewDriver = async () => {
      if (!driverFormRef.value) return

      try {
        await driverFormRef.value.validate()
        submitting.value = true

        // 模拟API调用
        setTimeout(() => {
          ElMessage.success('驾驶员添加成功！')
          addDriverDialogVisible.value = false
          submitting.value = false
          // 重置表单
          driverFormRef.value.resetFields()
        }, 1500)
      } catch (err) {
        console.error(err)
        ElMessage.error('请填写完整正确的信息')
      }
    }

    const exportDriverData = () => {
      ElMessage.success('驾驶员数据导出成功！')
    }

    const refreshSuggestions = () => {
      loading.value = true
      setTimeout(() => {
        loading.value = false
        ElMessage.success('AI建议已更新')
      }, 1000)
    }

    const applyScheduleChange = async () => {
      try {
        await ElMessageBox.confirm('确定要应用这个排班调整吗？', '确认操作', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
        ElMessage.success('排班调整已应用')
      } catch {
        // 用户取消操作
      }
    }

    const ignoreSuggestion = () => {
      ElMessage.info('已忽略该建议')
    }

    onMounted(() => {
      // 可以在这里加载额外的数据
    })

    return {
      rankPeriod,
      loading,
      addDriverDialogVisible,
      submitting,
      driverFormRef,
      sortedDrivers,
      availableVehicles,
      newDriverForm,
      driverRules,
      upcomingSchedules,
      tableRowClassName,
      getScoreType,
      viewDriverDetails,
      showAddDriverDialog,
      submitNewDriver,
      exportDriverData,
      refreshSuggestions,
      applyScheduleChange,
      ignoreSuggestion,
      Plus,
      Download,
      Refresh,
      Warning
    }
  }
}
</script>

<style scoped>
.drivers-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.panel-header h2 {
  color: #1f2937;
  font-size: 24px;
}

.content-split {
  display: flex;
  gap: 20px;
  flex: 1;
  min-height: 0;
}

.rank-panel {
  flex: 2;
  background: white;
  padding: 20px;
  border-radius: 12px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
  display: flex;
  flex-direction: column;
}

.schedule-panel {
  flex: 1;
  background: white;
  padding: 20px;
  border-radius: 12px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.section-header h3 {
  color: #1f2937;
  font-size: 16px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
}

:deep(.warning-row) {
  background-color: #fef2f2;
}

.status-badge {
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
}

.status-badge.red {
  background: #fee2e2;
  color: #991b1b;
}

.status-badge.green {
  background: #d1fae5;
  color: #065f46;
}

.status-badge.gray {
  background: #f3f4f6;
  color: #374151;
}

.ai-suggestion-card {
  border: 1px solid #fed7aa;
  background: #fff7ed;
  padding: 20px;
  border-radius: 8px;
}

.suggestion-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: bold;
  color: #c2410c;
  margin-bottom: 10px;
}

.action-box {
  margin: 15px 0;
  background: white;
  padding: 15px;
  border-radius: 6px;
}

.action-title {
  font-size: 14px;
  color: #666;
  margin-bottom: 10px;
  font-weight: 600;
}

.schedule-change {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 14px;
  margin-bottom: 8px;
  padding: 8px;
  border-radius: 4px;
  background: #f8fafc;
}

.old {
  color: #6b7280;
  text-decoration: line-through;
}

.arrow {
  color: #9ca3af;
}

.new {
  font-weight: 600;
  color: #1f2937;
}

.new.good {
  color: #10b981;
}

.suggestion-actions {
  display: flex;
  gap: 10px;
}

.full-btn {
  flex: 1;
}

.upcoming-schedule h4 {
  color: #1f2937;
  margin-bottom: 15px;
  font-size: 14px;
  font-weight: 600;
}

.schedule-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.schedule-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px;
  border: 1px solid #f3f4f6;
  border-radius: 6px;
  transition: all 0.2s ease;
}

.schedule-item:hover {
  background: #f9fafb;
  border-color: #e5e7eb;
}

.schedule-time {
  font-weight: 600;
  color: #1f2937;
  min-width: 80px;
}

.schedule-driver {
  font-weight: 500;
  color: #374151;
  min-width: 60px;
}

.schedule-route {
  color: #6b7280;
  font-size: 13px;
  flex: 1;
  margin: 0 10px;
}

@media (max-width: 1200px) {
  .content-split {
    flex-direction: column;
  }

  .rank-panel,
  .schedule-panel {
    flex: none;
  }
}

:deep(.el-table .warning-row) {
  --el-table-tr-bg-color: #fef2f2;
}
</style>
