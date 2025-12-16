<template>
  <div class="settings-panel">
    <div class="panel-header">
      <h2>系统设置</h2>
      <el-button type="primary" @click="saveSettings" :loading="saving">
        <el-icon><Check /></el-icon>
        保存设置
      </el-button>
    </div>

    <div class="settings-content">
      <el-tabs v-model="activeTab" class="settings-tabs">
        <!-- 基本设置 -->
        <el-tab-pane label="基本设置" name="basic">
          <div class="tab-content">
            <el-card class="setting-card">
              <template #header>
                <div class="card-header">
                  <span>企业信息</span>
                </div>
              </template>
              <el-form :model="settings.basic" label-width="120px">
                <el-form-item label="企业名称">
                  <el-input v-model="settings.basic.companyName" />
                </el-form-item>
                <el-form-item label="联系人">
                  <el-input v-model="settings.basic.contactPerson" />
                </el-form-item>
                <el-form-item label="联系电话">
                  <el-input v-model="settings.basic.contactPhone" />
                </el-form-item>
                <el-form-item label="企业地址">
                  <el-input v-model="settings.basic.address" type="textarea" :rows="2" />
                </el-form-item>
              </el-form>
            </el-card>

            <el-card class="setting-card">
              <template #header>
                <div class="card-header">
                  <span>系统参数</span>
                </div>
              </template>
              <el-form :model="settings.basic" label-width="120px">
                <el-form-item label="数据保存周期">
                  <el-select v-model="settings.basic.dataRetention" style="width: 200px">
                    <el-option label="3个月" value="3" />
                    <el-option label="6个月" value="6" />
                    <el-option label="1年" value="12" />
                    <el-option label="2年" value="24" />
                  </el-select>
                </el-form-item>
                <el-form-item label="自动备份">
                  <el-switch v-model="settings.basic.autoBackup" />
                  <span class="switch-label">开启后每天自动备份数据</span>
                </el-form-item>
                <el-form-item label="备份时间">
                  <el-time-picker
                    v-model="settings.basic.backupTime"
                    :disabled="!settings.basic.autoBackup"
                    value-format="HH:mm"
                  />
                </el-form-item>
              </el-form>
            </el-card>
          </div>
        </el-tab-pane>

        <!-- 预警设置 -->
        <el-tab-pane label="预警设置" name="alerts">
          <div class="tab-content">
            <el-card class="setting-card">
              <template #header>
                <div class="card-header">
                  <span>疲劳检测阈值</span>
                </div>
              </template>
              <div class="threshold-settings">
                <div class="threshold-item">
                  <div class="threshold-info">
                    <div class="threshold-name">PERCLOS 阈值</div>
                    <div class="threshold-desc">眼睛闭合时间占特定时间周期的百分比</div>
                  </div>
                  <div class="threshold-control">
                    <el-slider
                      v-model="settings.alerts.perclosThreshold"
                      :min="10"
                      :max="50"
                      :step="5"
                      show-stops
                      show-input
                    />
                    <div class="threshold-value">
                      {{ settings.alerts.perclosThreshold }}%
                    </div>
                  </div>
                </div>

                <div class="threshold-item">
                  <div class="threshold-info">
                    <div class="threshold-name">连续驾驶时间</div>
                    <div class="threshold-desc">最大连续驾驶时间限制</div>
                  </div>
                  <div class="threshold-control">
                    <el-slider
                      v-model="settings.alerts.driveTimeThreshold"
                      :min="1"
                      :max="8"
                      :step="0.5"
                      show-stops
                      show-input
                    />
                    <div class="threshold-value">
                      {{ settings.alerts.driveTimeThreshold }}小时
                    </div>
                  </div>
                </div>

                <div class="threshold-item">
                  <div class="threshold-info">
                    <div class="threshold-name">分心驾驶检测</div>
                    <div class="threshold-desc">头部偏离正前方角度阈值</div>
                  </div>
                  <div class="threshold-control">
                    <el-slider
                      v-model="settings.alerts.distractionThreshold"
                      :min="10"
                      :max="60"
                      :step="5"
                      show-stops
                      show-input
                    />
                    <div class="threshold-value">
                      {{ settings.alerts.distractionThreshold }}°
                    </div>
                  </div>
                </div>
              </div>
            </el-card>

            <el-card class="setting-card">
              <template #header>
                <div class="card-header">
                  <span>预警通知方式</span>
                </div>
              </template>
              <div class="notification-settings">
                <el-checkbox-group v-model="settings.alerts.notificationMethods">
                  <el-checkbox label="system">系统内通知</el-checkbox>
                  <el-checkbox label="sms">短信通知</el-checkbox>
                  <el-checkbox label="email">邮件通知</el-checkbox>
                  <el-checkbox label="voice">语音播报</el-checkbox>
                </el-checkbox-group>

                <div class="notification-recipients">
                  <div class="setting-label">通知接收人</div>
                  <el-tag
                    v-for="recipient in settings.alerts.recipients"
                    :key="recipient.id"
                    closable
                    @close="removeRecipient(recipient.id)"
                  >
                    {{ recipient.name }} ({{ recipient.phone }})
                  </el-tag>
                  <el-button class="add-recipient-btn" text @click="addRecipient">
                    <el-icon><Plus /></el-icon>
                    添加接收人
                  </el-button>
                </div>
              </div>
            </el-card>
          </div>
        </el-tab-pane>

        <!-- 设备管理 -->
        <el-tab-pane label="设备管理" name="devices">
          <div class="tab-content">
            <el-card class="setting-card">
              <template #header>
                <div class="card-header">
                  <span>车辆设备列表</span>
                  <el-button type="primary" size="small" @click="showAddDeviceDialog">
                    <el-icon><Plus /></el-icon>
                    添加设备
                  </el-button>
                </div>
              </template>

              <el-table :data="devices" style="width: 100%">
                <el-table-column prop="vehicle" label="车辆" />
                <el-table-column prop="deviceId" label="设备ID" />
                <el-table-column prop="status" label="状态">
                  <template #default="scope">
                    <el-tag :type="scope.row.status === 'online' ? 'success' : 'danger'">
                      {{ scope.row.status === 'online' ? '在线' : '离线' }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="lastActive" label="最后活跃" />
                <el-table-column label="操作" width="150">
                  <template #default="scope">
                    <el-button size="small" @click="editDevice(scope.row)">编辑</el-button>
                    <el-button size="small" type="danger" @click="removeDevice(scope.row)">
                      移除
                    </el-button>
                  </template>
                </el-table-column>
              </el-table>
            </el-card>

            <el-card class="setting-card">
              <template #header>
                <div class="card-header">
                  <span>设备配置</span>
                </div>
              </template>
              <div class="device-config">
                <el-form label-width="120px">
                  <el-form-item label="数据上传频率">
                    <el-radio-group v-model="settings.devices.uploadFrequency">
                      <el-radio label="realtime">实时上传</el-radio>
                      <el-radio label="5s">5秒</el-radio>
                      <el-radio label="10s">10秒</el-radio>
                      <el-radio label="30s">30秒</el-radio>
                    </el-radio-group>
                  </el-form-item>
                  <el-form-item label="视频质量">
                                      <el-select v-model="settings.devices.videoQuality" style="width: 200px">
                                        <el-option label="高清 (1080p)" value="1080p" />
                                        <el-option label="标清 (720p)" value="720p" />
                                        <el-option label="流畅 (480p)" value="480p" />
                                      </el-select>
                  </el-form-item>
                  <el-form-item label="存储策略">
                    <el-radio-group v-model="settings.devices.storageStrategy">
                      <el-radio label="cloud">云端存储</el-radio>
                      <el-radio label="local">本地存储</el-radio>
                      <el-radio label="hybrid">混合存储</el-radio>
                    </el-radio-group>
                  </el-form-item>
                </el-form>
              </div>
            </el-card>
          </div>
        </el-tab-pane>

        <!-- 账户安全 -->
        <el-tab-pane label="账户安全" name="security">
          <div class="tab-content">
            <el-card class="setting-card">
              <template #header>
                <div class="card-header">
                  <span>修改密码</span>
                </div>
              </template>
              <el-form :model="passwordForm" :rules="passwordRules" ref="passwordFormRef" label-width="120px">
                <el-form-item label="当前密码" prop="currentPassword">
                  <el-input v-model="passwordForm.currentPassword" type="password" show-password />
                </el-form-item>
                <el-form-item label="新密码" prop="newPassword">
                  <el-input v-model="passwordForm.newPassword" type="password" show-password />
                </el-form-item>
                <el-form-item label="确认新密码" prop="confirmPassword">
                  <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" @click="changePassword">修改密码</el-button>
                </el-form-item>
              </el-form>
            </el-card>

            <el-card class="setting-card">
              <template #header>
                <div class="card-header">
                  <span>登录安全</span>
                </div>
              </template>
              <div class="security-settings">
                <div class="security-item">
                  <div class="security-info">
                    <div class="security-name">双重认证</div>
                    <div class="security-desc">为账户开启额外的安全保护</div>
                  </div>
                  <el-switch v-model="settings.security.twoFactorAuth" />
                </div>

                <div class="security-item">
                  <div class="security-info">
                    <div class="security-name">登录会话管理</div>
                    <div class="security-desc">管理当前登录的设备</div>
                  </div>
                  <el-button @click="viewSessions">查看会话</el-button>
                </div>

                <div class="security-item">
                  <div class="security-info">
                    <div class="security-name">登录历史</div>
                    <div class="security-desc">查看最近的登录活动</div>
                  </div>
                  <el-button @click="viewLoginHistory">查看历史</el-button>
                </div>
              </div>
            </el-card>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script lang="ts">
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Check, Plus } from '@element-plus/icons-vue'

export default {
  name: 'SettingsPanel',
  setup() {
    const activeTab = ref('basic')
    const saving = ref(false)
    const passwordFormRef = ref(null)

    const settings = reactive({
      basic: {
        companyName: '运输有限公司',
        contactPerson: '张经理',
        contactPhone: '13800138000',
        address: '北京市朝阳区某某街道123号',
        dataRetention: '12',
        autoBackup: true,
        backupTime: '02:00'
      },
      alerts: {
        perclosThreshold: 30,
        driveTimeThreshold: 4,
        distractionThreshold: 30,
        notificationMethods: ['system', 'sms'],
        recipients: [
          { id: 1, name: '张经理', phone: '13800138000' },
          { id: 2, name: '李主管', phone: '13900139000' }
        ]
      },
      devices: {
        uploadFrequency: 'realtime',
        videoQuality: '720p',
        storageStrategy: 'cloud'
      },
      security: {
        twoFactorAuth: false
      }
    })

    const passwordForm = reactive({
      currentPassword: '',
      newPassword: '',
      confirmPassword: ''
    })

    const passwordRules = {
      currentPassword: [
        { required: true, message: '请输入当前密码', trigger: 'blur' }
      ],
      newPassword: [
        { required: true, message: '请输入新密码', trigger: 'blur' },
        { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
      ],
      confirmPassword: [
        { required: true, message: '请确认新密码', trigger: 'blur' },
        {
          validator: (rule, value, callback) => {
            if (value !== passwordForm.newPassword) {
              callback(new Error('两次输入的密码不一致'))
            } else {
              callback()
            }
          },
          trigger: 'blur'
        }
      ]
    }

    const devices = ref([
      {
        id: 1,
        vehicle: '京A·88888',
        deviceId: 'DEV001',
        status: 'online',
        lastActive: '2023-11-26 14:30:25'
      },
      {
        id: 2,
        vehicle: '京C·66666',
        deviceId: 'DEV002',
        status: 'online',
        lastActive: '2023-11-26 14:28:10'
      },
      {
        id: 3,
        vehicle: '津B·12345',
        deviceId: 'DEV003',
        status: 'offline',
        lastActive: '2023-11-25 18:15:30'
      }
    ])

    const saveSettings = async () => {
      saving.value = true
      // 模拟API调用
      setTimeout(() => {
        saving.value = false
        ElMessage.success('设置保存成功！')
      }, 1500)
    }

    const removeRecipient = (id) => {
      settings.alerts.recipients = settings.alerts.recipients.filter(r => r.id !== id)
    }

    const addRecipient = () => {
      ElMessage.info('添加接收人功能开发中...')
    }

    const showAddDeviceDialog = () => {
      ElMessage.info('添加设备功能开发中...')
    }

    const editDevice = (device) => {
      ElMessage.info(`编辑设备 ${device.deviceId}`)
    }

    const removeDevice = async (device) => {
      try {
        await ElMessageBox.confirm(
          `确定要移除设备 ${device.deviceId} 吗？`,
          '确认移除',
          {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning'
          }
        )
        devices.value = devices.value.filter(d => d.id !== device.id)
        ElMessage.success('设备移除成功')
      } catch {
        // 用户取消操作
      }
    }

    const changePassword = async () => {
      if (!passwordFormRef.value) return

      try {
        await passwordFormRef.value.validate()
        // 模拟API调用
        ElMessage.success('密码修改成功！')
        passwordFormRef.value.resetFields()
      } catch (err) {
        console.error(err)
        ElMessage.error('请填写正确的密码信息')
      }
    }

    const viewSessions = () => {
      ElMessage.info('查看登录会话功能开发中...')
    }

    const viewLoginHistory = () => {
      ElMessage.info('查看登录历史功能开发中...')
    }

    return {
      activeTab,
      saving,
      passwordFormRef,
      settings,
      passwordForm,
      passwordRules,
      devices,
      saveSettings,
      removeRecipient,
      addRecipient,
      showAddDeviceDialog,
      editDevice,
      removeDevice,
      changePassword,
      viewSessions,
      viewLoginHistory,
      Check,
      Plus
    }
  }
}
</script>

<style scoped>
.settings-panel {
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

.settings-content {
  flex: 1;
  background: white;
  border-radius: 12px;
  overflow: hidden;
}

:deep(.settings-tabs) {
  height: 100%;
  display: flex;
  flex-direction: column;
}

:deep(.settings-tabs .el-tabs__header) {
  margin: 0;
  padding: 0 20px;
  background: #f8fafc;
}

:deep(.settings-tabs .el-tabs__content) {
  flex: 1;
  padding: 0;
}

.tab-content {
  padding: 20px;
  height: 100%;
  overflow-y: auto;
}

.setting-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-header span {
  font-weight: 600;
  color: #1f2937;
}

.threshold-settings {
  display: flex;
  flex-direction: column;
  gap: 30px;
}

.threshold-item {
  display: flex;
  gap: 20px;
  align-items: center;
}

.threshold-info {
  flex: 1;
  min-width: 200px;
}

.threshold-name {
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 4px;
}

.threshold-desc {
  font-size: 12px;
  color: #6b7280;
}

.threshold-control {
  flex: 2;
  display: flex;
  align-items: center;
  gap: 15px;
}

.threshold-value {
  min-width: 60px;
  text-align: center;
  font-weight: 600;
  color: #3b82f6;
}

:deep(.threshold-control .el-slider) {
  flex: 1;
}

.notification-settings {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

:deep(.el-checkbox-group) {
  display: flex;
  gap: 20px;
}

.notification-recipients {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.setting-label {
  font-weight: 600;
  color: #374151;
  margin-bottom: 5px;
}

:deep(.notification-recipients .el-tag) {
  margin-right: 8px;
  margin-bottom: 8px;
}

.add-recipient-btn {
  align-self: flex-start;
}

.device-config {
  max-width: 500px;
}

.security-settings {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.security-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 0;
  border-bottom: 1px solid #f3f4f6;
}

.security-item:last-child {
  border-bottom: none;
}

.security-info {
  flex: 1;
}

.security-name {
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 4px;
}

.security-desc {
  font-size: 12px;
  color: #6b7280;
}

.switch-label {
  margin-left: 10px;
  color: #6b7280;
  font-size: 14px;
}

@media (max-width: 768px) {
  .threshold-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }

  .threshold-control {
    width: 100%;
  }

  :deep(.el-checkbox-group) {
    flex-direction: column;
    gap: 10px;
  }
}
</style>
