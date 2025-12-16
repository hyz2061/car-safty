<template>
  <div class="dashboard-panel">
    <div class="stats-row">
      <div class="stat-card">
        <div class="stat-icon success">
          <el-icon><TrendCharts /></el-icon>
        </div>
        <div class="stat-content">
          <div class="stat-title">车队安全评分</div>
          <div class="stat-val text-success">92.5</div>
          <div class="stat-desc">较昨日 +1.2% 📈</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon warning">
          <el-icon><Warning /></el-icon>
        </div>
        <div class="stat-content">
          <div class="stat-title">今日疲劳预警</div>
          <div class="stat-val text-warning">18</div>
          <div class="stat-desc">高风险时段: 14:00-16:00</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon info">
          <el-icon><Monitor /></el-icon>
        </div>
        <div class="stat-content">
          <div class="stat-title">在线车辆/总数</div>
          <div class="stat-val text-info">42/50</div>
          <div class="stat-desc">在线率 84%</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon primary">
          <el-icon><ChatDotRound /></el-icon>
        </div>
        <div class="stat-content">
          <div class="stat-title">违规阻断次数</div>
          <div class="stat-val">5</div>
          <div class="stat-desc">自动语音干预成功</div>
        </div>
      </div>
    </div>

    <div class="charts-row">
      <div class="chart-box big">
        <div class="chart-header">
          <h3>疲劳高发时段分析 (24H)</h3>
          <el-select v-model="timeRange" size="small" style="width: 120px">
            <el-option label="今日" value="today" />
            <el-option label="本周" value="week" />
            <el-option label="本月" value="month" />
          </el-select>
        </div>
        <div ref="trendChartRef" class="chart-canvas"></div>
      </div>

      <div class="chart-box small">
        <div class="chart-header">
          <h3>高风险驾驶员识别</h3>
        </div>
        <div ref="radarChartRef" class="chart-canvas"></div>
      </div>
    </div>

    <div class="bottom-row">
      <div class="recent-alerts">
        <div class="section-header">
          <h3>最近预警事件</h3>
          <el-button text type="primary">查看全部</el-button>
        </div>
        <div class="alerts-list">
          <div v-for="alert in recentAlerts" :key="alert.id" class="alert-item">
            <div class="alert-icon" :class="alert.type">
              <el-icon>
                <component :is="alert.icon" />
              </el-icon>
            </div>
            <div class="alert-content">
              <div class="alert-title">{{ alert.title }}</div>
              <div class="alert-desc">{{ alert.description }}</div>
              <div class="alert-time">{{ alert.time }}</div>
            </div>
            <el-tag :type="alert.severity" size="small">{{ alert.severityText }}</el-tag>
          </div>
        </div>
      </div>

      <div class="quick-actions">
        <div class="section-header">
          <h3>快速操作</h3>
        </div>
        <div class="actions-grid">
          <div class="action-item" @click="handleQuickAction('report')">
            <div class="action-icon primary">
              <el-icon><Document /></el-icon>
            </div>
            <div class="action-text">生成日报</div>
          </div>
          <div class="action-item" @click="handleQuickAction('alert')">
            <div class="action-icon warning">
              <el-icon><Bell /></el-icon>
            </div>
            <div class="action-text">批量提醒</div>
          </div>
          <div class="action-item" @click="handleQuickAction('schedule')">
            <div class="action-icon success">
              <el-icon><Calendar /></el-icon>
            </div>
            <div class="action-text">排班调整</div>
          </div>
          <div class="action-item" @click="handleQuickAction('settings')">
            <div class="action-icon info">
              <el-icon><Setting /></el-icon>
            </div>
            <div class="action-text">系统设置</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script lang="ts">
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import {
  TrendCharts,
  Warning,
  Monitor,
  ChatDotRound,
  Bell,
  Document,
  Calendar,
  Setting
} from '@element-plus/icons-vue'

export default {
  name: 'DashboardPanel',
  setup() {
    const timeRange = ref('today')
    const trendChartRef = ref(null)
    const radarChartRef = ref(null)

    let trendChart = null
    let radarChart = null

    const recentAlerts = ref([
      {
        id: 1,
        type: 'fatigue',
        icon: 'Warning',
        title: '疲劳驾驶预警',
        description: '驾驶员李四 - 京C·66666',
        time: '10分钟前',
        severity: 'danger',
        severityText: '高风险'
      },
      {
        id: 2,
        type: 'distraction',
        icon: 'ChatDotRound',
        title: '分心驾驶检测',
        description: '驾驶员张三 - 京A·88888',
        time: '25分钟前',
        severity: 'warning',
        severityText: '中风险'
      },
      {
        id: 3,
        type: 'speed',
        icon: 'Monitor',
        title: '超速预警',
        description: '驾驶员王五 - 津B·12345',
        time: '1小时前',
        severity: 'warning',
        severityText: '中风险'
      },
      {
        id: 4,
        type: 'offline',
        icon: 'VideoCamera',
        title: '设备离线',
        description: '车辆沪A·99999',
        time: '2小时前',
        severity: 'info',
        severityText: '低风险'
      }
    ])

    const initCharts = () => {
      nextTick(() => {
        // 趋势图表
        if (trendChartRef.value) {
          trendChart = echarts.init(trendChartRef.value)
          trendChart.setOption({
            tooltip: {
              trigger: 'axis',
              formatter: function(params) {
                return `时间: ${params[0].name}<br/>疲劳事件: ${params[0].value}次`
              }
            },
            grid: {
              left: '3%',
              right: '4%',
              bottom: '3%',
              top: '10%',
              containLabel: true
            },
            xAxis: {
              type: 'category',
              boundaryGap: false,
              data: ['00:00', '04:00', '08:00', '12:00', '16:00', '20:00', '24:00']
            },
            yAxis: {
              type: 'value',
              name: '事件次数'
            },
            series: [
              {
                name: '疲劳事件数',
                type: 'line',
                smooth: true,
                lineStyle: {
                  width: 3,
                  color: '#ef4444'
                },
                areaStyle: {
                  color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                    { offset: 0, color: 'rgba(239,68,68,0.5)' },
                    { offset: 1, color: 'rgba(239,68,68,0.1)' }
                  ])
                },
                itemStyle: {
                  color: '#ef4444'
                },
                data: [2, 15, 5, 8, 25, 10, 3]
              }
            ]
          })
        }

        // 雷达图表
        if (radarChartRef.value) {
          radarChart = echarts.init(radarChartRef.value)
          radarChart.setOption({
            radar: {
              indicator: [
                { name: '闭眼时长', max: 100 },
                { name: '哈欠频率', max: 100 },
                { name: '头部姿态', max: 100 },
                { name: '车道偏离', max: 100 },
                { name: '急加减速', max: 100 }
              ],
              shape: 'circle',
              splitNumber: 5,
              axisName: {
                color: '#6b7280',
                fontSize: 12
              },
              splitArea: {
                areaStyle: {
                  color: ['rgba(255,255,255,0.8)', 'rgba(255,255,255,0.4)']
                }
              }
            },
            series: [{
              name: '高风险驾驶员特征',
              type: 'radar',
              data: [
                {
                  value: [80, 90, 60, 70, 50],
                  name: '李四 (高危)',
                  itemStyle: { color: '#ef4444' },
                  lineStyle: { color: '#ef4444', width: 2 },
                  areaStyle: { color: 'rgba(239,68,68,0.3)' }
                },
                {
                  value: [20, 30, 15, 25, 10],
                  name: '平均水平',
                  itemStyle: { color: '#3b82f6' },
                  lineStyle: { color: '#3b82f6', width: 2 },
                  areaStyle: { color: 'rgba(59,130,246,0.3)' }
                }
              ]
            }]
          })
        }
      })
    }

    const handleQuickAction = (action) => {
      const actions = {
        report: '正在生成日报...',
        alert: '发送批量提醒...',
        schedule: '打开排班调整...',
        settings: '跳转到系统设置...'
      }
      ElMessage.info(actions[action] || '操作执行中...')
    }

    const handleResize = () => {
      if (trendChart) trendChart.resize()
      if (radarChart) radarChart.resize()
    }

    onMounted(() => {
      initCharts()
      window.addEventListener('resize', handleResize)
    })

    onUnmounted(() => {
      if (trendChart) trendChart.dispose()
      if (radarChart) radarChart.dispose()
      window.removeEventListener('resize', handleResize)
    })

    return {
      timeRange,
      trendChartRef,
      radarChartRef,
      recentAlerts,
      handleQuickAction,
      TrendCharts,
      Warning,
      Monitor,
      ChatDotRound,
      Bell,
      Document,
      Calendar,
      Setting
    }
  }
}
</script>

<style scoped>
.dashboard-panel {
  display: flex;
  flex-direction: column;
  gap: 20px;
  height: 100%;
}

.stats-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.stat-card {
  background: white;
  padding: 20px;
  border-radius: 12px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
  display: flex;
  align-items: center;
  gap: 15px;
  transition: transform 0.2s ease;
}

.stat-card:hover {
  transform: translateY(-2px);
}

.stat-icon {
  width: 50px;
  height: 50px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
}

.stat-icon.success {
  background: #d1fae5;
  color: #10b981;
}

.stat-icon.warning {
  background: #fef3c7;
  color: #f59e0b;
}

.stat-icon.info {
  background: #dbeafe;
  color: #3b82f6;
}

.stat-icon.primary {
  background: #e0e7ff;
  color: #6366f1;
}

.stat-content {
  flex: 1;
}

.stat-title {
  font-size: 14px;
  color: #6b7280;
  margin-bottom: 5px;
}

.stat-val {
  font-size: 28px;
  font-weight: bold;
  margin: 5px 0;
}

.stat-desc {
  font-size: 12px;
  color: #9ca3af;
}

.text-success { color: #10b981; }
.text-warning { color: #f59e0b; }
.text-info { color: #3b82f6; }

.charts-row {
  display: flex;
  gap: 20px;
  height: 400px;
}

.chart-box {
  background: white;
  border-radius: 12px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
}

.chart-box.big {
  flex: 2;
}

.chart-box.small {
  flex: 1;
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.chart-header h3 {
  color: #1f2937;
  font-size: 16px;
  font-weight: 600;
}

.chart-canvas {
  flex: 1;
  width: 100%;
  height: 100%;
}

.bottom-row {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 20px;
}

.recent-alerts,
.quick-actions {
  background: white;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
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
}

.alerts-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.alert-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 8px;
  border: 1px solid #f3f4f6;
  transition: all 0.2s ease;
}

.alert-item:hover {
  background: #f9fafb;
  border-color: #e5e7eb;
}

.alert-icon {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.alert-icon.fatigue {
  background: #fee2e2;
  color: #ef4444;
}

.alert-icon.distraction {
  background: #fef3c7;
  color: #f59e0b;
}

.alert-icon.speed {
  background: #dbeafe;
  color: #3b82f6;
}

.alert-icon.offline {
  background: #f3f4f6;
  color: #6b7280;
}

.alert-content {
  flex: 1;
}

.alert-title {
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 2px;
}

.alert-desc {
  font-size: 12px;
  color: #6b7280;
  margin-bottom: 2px;
}

.alert-time {
  font-size: 11px;
  color: #9ca3af;
}

.actions-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 15px;
}

.action-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 20px;
  border: 2px dashed #e5e7eb;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.action-item:hover {
  border-color: #3b82f6;
  background: #f8fafc;
}

.action-icon {
  width: 50px;
  height: 50px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
}

.action-icon.primary {
  background: #e0e7ff;
  color: #6366f1;
}

.action-icon.warning {
  background: #fef3c7;
  color: #f59e0b;
}

.action-icon.success {
  background: #d1fae5;
  color: #10b981;
}

.action-icon.info {
  background: #dbeafe;
  color: #3b82f6;
}

.action-text {
  font-weight: 600;
  color: #374151;
  text-align: center;
}

@media (max-width: 1200px) {
  .stats-row {
    grid-template-columns: repeat(2, 1fr);
  }

  .charts-row {
    flex-direction: column;
    height: auto;
  }

  .bottom-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .stats-row {
    grid-template-columns: 1fr;
  }

  .actions-grid {
    grid-template-columns: 1fr;
  }
}
</style>
