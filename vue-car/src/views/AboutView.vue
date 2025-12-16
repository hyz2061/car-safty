<template>
  <div class="app-layout">
    <aside class="sidebar">
      <div class="logo-container">
        <div class="logo-icon">
          <el-icon><Monitor /></el-icon>
        </div>
        <div class="logo-text">
          <div class="main-title">PANDA-X</div>
          <div class="sub-title">智驾安全防御平台</div>
        </div>
      </div>

      <nav class="nav-menu">
        <div
          v-for="item in menuItems"
          :key="item.id"
          class="nav-item"
          :class="{ active: currentView === item.id }"
          @click="changeView(item.id)"
        >
          <el-icon :size="18"><component :is="item.icon" /></el-icon>
          <span class="nav-label">{{ item.label }}</span>
        </div>
      </nav>

      <div class="user-profile">
        <el-avatar :size="32" style="background: #1677ff; font-size: 12px;">Admin</el-avatar>
        <div class="user-info">
          <div class="user-name">系统管理员</div>
          <div class="user-role">总控中心</div>
        </div>
        <el-icon class="logout-icon"><SwitchButton /></el-icon>
      </div>
    </aside>

    <main class="main-content">
      <header class="top-header">
        <div class="header-left">
          <div class="breadcrumb">
            <span class="crumb-root">首页</span>
            <span class="separator">/</span>
            <span class="crumb-current">{{ currentMenuLabel }}</span>
          </div>
        </div>

        <div class="header-right">
          <div class="status-widget">
            <span class="status-item"><el-icon><Sunny /></el-icon> 北京 26°C</span>
            <span class="divider"></span>
            <span class="status-item text-success"><el-icon><Connection /></el-icon> 系统正常</span>
          </div>

          <div class="system-time">{{ currentTime }}</div>

          <div class="action-buttons">
            <el-tooltip content="全屏模式">
              <div class="icon-btn" @click="toggleFullscreen">
                <el-icon><FullScreen /></el-icon>
              </div>
            </el-tooltip>
            <el-tooltip content="告警通知">
              <div class="icon-btn" @click="showNotificationDrawer = true">
                <el-badge :value="alertLog.length" :max="99" is-dot class="custom-badge">
                  <el-icon><Bell /></el-icon>
                </el-badge>
              </div>
            </el-tooltip>
          </div>

          <el-button type="primary" class="export-btn" :loading="exportLoading" @click="handleExport">
            <el-icon style="margin-right: 6px"><Download /></el-icon> 数据导出
          </el-button>
        </div>
      </header>

      <div class="view-viewport" :class="{ 'is-fullscreen': isFullscreen }">
        <transition name="el-fade-in-linear" mode="out-in">

          <div v-if="currentView === 'map'" class="view-container map-view" key="map">
            <div class="map-wrapper">
              <div id="amap-container"></div>

              <div class="map-stats-bar">
                <div class="stat-item">
                  <div class="label">在线车辆</div>
                  <div class="value text-primary">{{ activeVehicles.filter(v => v.status === 'online').length }} <span class="unit">辆</span></div>
                </div>
                <div class="divider"></div>
                <div class="stat-item">
                  <div class="label">今日告警</div>
                  <div class="value text-danger">{{ totalAlerts }} <span class="unit">次</span></div>
                </div>
                <div class="divider"></div>
                <div class="stat-item">
                  <div class="label">覆盖区域</div>
                  <div class="value">12 <span class="unit">省</span></div>
                </div>
              </div>

              <div class="map-side-panel">
                <div class="panel-card">
                  <div class="card-title">设备状态分布</div>
                  <div ref="mapPieChartRef" class="chart-box"></div>
                </div>

                <div class="panel-card">
                  <div class="card-title">实时告警列表</div>
                  <div class="mini-log-list">
                    <div v-for="log in alertLog.slice(0,5)" :key="log.id" class="mini-log-item">
                      <span class="time">{{ log.time }}</span>
                      <span class="plate">{{ log.plate }}</span>
                      <span class="type" :class="log.typeClass">{{ log.type }}</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div v-else-if="currentView === 'dashboard'" class="view-container dashboard-view" key="dashboard">
            <div class="kpi-grid">
              <div class="kpi-card">
                <div class="kpi-icon icon-bg-primary"><el-icon><DataLine /></el-icon></div>
                <div class="kpi-content">
                  <div class="label">车队安全评分</div>
                  <div class="value">92.5</div>
                  <div class="trend up">环比 +1.2% <el-icon><Top /></el-icon></div>
                </div>
              </div>
              <div class="kpi-card">
                <div class="kpi-icon icon-bg-danger"><el-icon><WarningFilled /></el-icon></div>
                <div class="kpi-content">
                  <div class="label">今日疲劳预警</div>
                  <div class="value">{{ totalAlerts }}</div>
                  <div class="trend down">较昨日 -5% <el-icon><Bottom /></el-icon></div>
                </div>
              </div>
              <div class="kpi-card">
                <div class="kpi-icon icon-bg-success"><el-icon><Van /></el-icon></div>
                <div class="kpi-content">
                  <div class="label">车辆在线率</div>
                  <div class="value">98.2%</div>
                  <div class="trend">运行平稳</div>
                </div>
              </div>
              <div class="kpi-card">
                <div class="kpi-icon icon-bg-warning"><el-icon><Timer /></el-icon></div>
                <div class="kpi-content">
                  <div class="label">平均行驶时长</div>
                  <div class="value">6.8h</div>
                  <div class="trend">合规</div>
                </div>
              </div>
            </div>

            <div class="chart-grid-layout">
              <div class="grid-col-8">
                <div class="content-card">
                  <div class="card-header">
                    <span class="title">疲劳趋势分析 (24H)</span>
                    <el-radio-group v-model="timeRange" size="small">
                      <el-radio-button label="today">今日</el-radio-button>
                      <el-radio-button label="week">本周</el-radio-button>
                    </el-radio-group>
                  </div>
                  <div ref="trendChartRef" class="chart-canvas"></div>
                </div>
              </div>
              <div class="grid-col-4">
                <div class="content-card">
                  <div class="card-header"><span class="title">风险因子画像</span></div>
                  <div ref="radarChartRef" class="chart-canvas"></div>
                </div>
              </div>
            </div>
          </div>

          <div v-else-if="currentView === 'monitor'" class="view-container monitor-view" key="monitor">
            <div class="monitor-grid">
              <div class="monitor-card" v-for="car in activeVehicles" :key="car.id">
                <div class="card-top">
                  <div class="plate-number">{{ car.plate }}</div>
                  <div class="driver-tag"><el-icon><User /></el-icon> {{ car.driver }}</div>
                  <div class="status-badge" :class="car.status">
                    {{ car.status === 'warning' ? '异常' : '在线' }}
                  </div>
                </div>

                <div class="video-area">
                  <div v-if="car.isStreaming" class="live-stream">
                    <div class="stream-bg" :class="{'warning-bg': car.status === 'warning'}">
                      <div class="face-frame"></div>
                    </div>
                    <div class="stream-overlay">
                      <div class="overlay-item">
                        <span class="label">PERCLOS</span>
                        <span class="val" :class="car.perclos > 0.4 ? 'text-danger' : 'text-success'">{{ (car.perclos * 100).toFixed(0) }}%</span>
                      </div>
                      <div class="overlay-item">
                        <span class="label">车速</span>
                        <span class="val">85 km/h</span>
                      </div>
                    </div>
                    <div class="rec-status">● REC</div>
                  </div>
                  <div v-else class="offline-placeholder">
                    <el-icon :size="32"><VideoCamera /></el-icon>
                    <span>信号未连接</span>
                  </div>
                </div>

                <div class="card-actions">
                  <div class="risk-info">
                    风险等级：<span :style="{color: getRiskColor(car.risk), fontWeight: 'bold'}">{{ car.risk }}</span>
                  </div>
                  <el-button size="small" :type="car.isStreaming ? 'danger' : 'primary'" plain @click="toggleStream(car)">
                    {{ car.isStreaming ? '断开' : '实时连线' }}
                  </el-button>
                </div>
              </div>
            </div>
          </div>

          <div v-else-if="currentView === 'drivers'" class="view-container drivers-view" key="drivers">
            <div class="layout-row">
              <div class="content-card flex-1">
                <div class="card-header">
                  <span class="title">人员档案管理</span>
                  <div class="tools">
                    <el-input v-model="searchDriver" placeholder="输入姓名或工号" prefix-icon="Search" style="width: 200px; margin-right: 10px;" />
                    <el-button type="primary" icon="Plus" @click="showAddDriverDialog = true">新增人员</el-button>
                  </div>
                </div>
                <el-table :data="filteredDriverList" style="width: 100%" @row-click="handleDriverClick" highlight-current-row>
                  <el-table-column prop="id" label="工号" width="80" />
                  <el-table-column prop="name" label="姓名" width="100" />
                  <el-table-column prop="shift" label="当前排班">
                    <template #default="scope"><el-tag effect="plain" type="info">{{ scope.row.shift }}</el-tag></template>
                  </el-table-column>
                  <el-table-column prop="score" label="安全评分" sortable>
                    <template #default="scope">
                      <span :class="getScoreClass(scope.row.score)" style="font-weight:bold">{{ scope.row.score }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="status" label="状态">
                    <template #default="scope">
                      <el-tag :type="scope.row.statusClass" size="small">{{ scope.row.status }}</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="100">
                    <template #default>
                      <el-button link type="primary" size="small">详情</el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </div>

              <div class="side-col">
                <div class="content-card mb-20">
                  <div class="card-header"><span class="title">智能排班建议</span></div>
                  <div class="ai-box">
                    <el-alert title="疲劳风险预警" type="warning" description="驾驶员[李四]本周累计驾驶时长接近上限，建议调整为轮休。" :closable="false" show-icon />
                    <el-button type="warning" plain class="w-100 mt-10">一键优化排班</el-button>
                  </div>
                </div>

                <div v-if="selectedDriver" class="content-card">
                  <div class="card-header"><span class="title">个人画像: {{ selectedDriver.name }}</span></div>
                  <div class="profile-chart">
                    <div ref="personalRadarRef" style="width:100%; height:220px"></div>
                  </div>
                  <div class="profile-info">
                    <div class="info-row"><span>电话：</span>{{ selectedDriver.phone }}</div>
                    <div class="info-row"><span>所属：</span>物流一部</div>
                    <div class="info-row"><span>评级：</span><span class="text-primary">A级驾驶员</span></div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div v-else-if="currentView === 'settings'" class="view-container settings-view" key="settings">
            <div class="content-card setting-wrapper">
              <div class="card-header"><span class="title">系统参数配置</span></div>
              <el-form :model="settings" label-position="top" class="setting-form">
                <div class="form-section">
                  <h4>算法阈值设置</h4>
                  <el-row :gutter="40">
                    <el-col :span="12">
                      <el-form-item label="PERCLOS 疲劳判定阈值 (%)">
                        <el-slider v-model="settings.perclosThreshold" show-input />
                        <div class="form-tip">闭眼时间占比超过此数值触发一级告警</div>
                      </el-form-item>
                    </el-col>
                    <el-col :span="12">
                      <el-form-item label="哈欠检测灵敏度">
                        <el-select v-model="settings.yawnSensitivity" style="width: 100%">
                          <el-option label="高 (严格)" value="high" />
                          <el-option label="中 (标准)" value="medium" />
                          <el-option label="低 (宽松)" value="low" />
                        </el-select>
                      </el-form-item>
                    </el-col>
                  </el-row>
                </div>

                <el-divider />

                <div class="form-section">
                  <h4>联动策略</h4>
                  <el-form-item label="触发告警时的动作">
                    <el-checkbox-group v-model="settings.alarmTypes">
                      <el-checkbox label="tts" border>TTS 语音播报</el-checkbox>
                      <el-checkbox label="vibration" border>手环震动反馈</el-checkbox>
                      <el-checkbox label="sms" border>发送短信通知</el-checkbox>
                      <el-checkbox label="screen" border>终端弹窗提醒</el-checkbox>
                    </el-checkbox-group>
                  </el-form-item>
                </div>

                <div class="form-footer">
                  <el-button type="primary">保存配置</el-button>
                  <el-button>恢复默认</el-button>
                </div>
              </el-form>
            </div>
          </div>

        </transition>
      </div>

      <el-drawer v-model="showNotificationDrawer" title="告警通知中心" size="350px">
        <div class="notification-list">
          <div v-for="(log, idx) in alertLog" :key="idx" class="notify-item">
            <div class="icon-box" :class="log.typeClass === 'text-red' ? 'bg-danger-light' : 'bg-warning-light'">
              <el-icon :color="log.typeClass === 'text-red' ? '#f56c6c' : '#e6a23c'"><WarningFilled /></el-icon>
            </div>
            <div class="notify-content">
              <div class="n-title">{{ log.type }}</div>
              <div class="n-desc">{{ log.plate }} · {{ log.time }}</div>
            </div>
          </div>
        </div>
      </el-drawer>

      <el-dialog v-model="showAddDriverDialog" title="录入驾驶员" width="480px">
        <el-form :model="newDriverForm" label-width="80px">
          <el-form-item label="姓名"><el-input v-model="newDriverForm.name" /></el-form-item>
          <el-form-item label="工号"><el-input v-model="newDriverForm.id" /></el-form-item>
          <el-form-item label="电话"><el-input v-model="newDriverForm.phone" /></el-form-item>
          <el-form-item label="排班">
            <el-select v-model="newDriverForm.shift" style="width: 100%">
              <el-option label="早班" value="早班" /><el-option label="晚班" value="晚班" />
            </el-select>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="showAddDriverDialog = false">取消</el-button>
          <el-button type="primary" @click="handleAddDriver">确认</el-button>
        </template>
      </el-dialog>

    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick, shallowRef, onUnmounted, reactive } from 'vue';
import {
  Monitor, DataLine, User, Setting, Bell, VideoCamera,
  Download, Warning, Van, WarningFilled, Search, Plus,
  FullScreen, Connection, Sunny, Timer, Top, Bottom, SwitchButton
} from '@element-plus/icons-vue';
import * as echarts from 'echarts';
import AMapLoader from '@amap/amap-jsapi-loader';
import { ElMessage } from 'element-plus';

// --- 类型定义 ---
interface Vehicle { id: number; plate: string; driver: string; status: 'online' | 'warning' | 'offline'; risk: string; isStreaming: boolean; lat: number; lng: number; perclos: number; }
interface Driver { id: number; name: string; score: number; status: string; statusClass: string; shift: string; phone: string; radarData: number[]; }
interface AlertLog { id?: number; time: string; plate: string; type: string; typeClass: string; }

// --- 状态 ---
const currentView = ref('dashboard');
const timeRange = ref('today');
const currentTime = ref('');
const exportLoading = ref(false);
const searchDriver = ref('');
const isFullscreen = ref(false);
const showNotificationDrawer = ref(false);
const showAddDriverDialog = ref(false);

const newDriverForm = reactive({ name: '', id: '', phone: '', shift: '早班' });
const selectedDriver = ref<Driver | null>(null);
const settings = ref({ perclosThreshold: 40, yawnSensitivity: 'medium', alarmTypes: ['tts', 'screen'] });

const menuItems = [
  { id: 'dashboard', label: '控制台', icon: DataLine },
  { id: 'map', label: '全域地图', icon: Connection },
  { id: 'monitor', label: '实时监控', icon: Monitor },
  { id: 'drivers', label: '车队管理', icon: User },
  { id: 'settings', label: '系统设置', icon: Setting },
];
const currentMenuLabel = computed(() => menuItems.find(i => i.id === currentView.value)?.label);

// --- 模拟数据 ---
const activeVehicles = ref<Vehicle[]>([
  { id: 1, plate: '京A·88888', driver: '张三', status: 'online', risk: '低', isStreaming: true, lat: 39.9042, lng: 116.4074, perclos: 0.1 },
  { id: 2, plate: '京C·66666', driver: '李四', status: 'warning', risk: '高', isStreaming: true, lat: 39.92, lng: 116.46, perclos: 0.65 },
  { id: 3, plate: '津B·12345', driver: '王五', status: 'offline', risk: '无', isStreaming: false, lat: 39.88, lng: 116.35, perclos: 0 },
  { id: 4, plate: '沪A·12345', driver: '赵六', status: 'online', risk: '中', isStreaming: false, lat: 39.95, lng: 116.38, perclos: 0.2 },
]);

const driverList = ref<Driver[]>([
  { id: 101, name: '王五', score: 98, status: '休息中', statusClass: 'info', shift: '晚班', phone: '1380001', radarData: [10, 5, 0, 5, 10] },
  { id: 102, name: '张三', score: 92, status: '行驶中', statusClass: 'success', shift: '早班', phone: '1380002', radarData: [20, 10, 5, 10, 20] },
  { id: 103, name: '赵六', score: 85, status: '行驶中', statusClass: 'success', shift: '早班', phone: '1380003', radarData: [30, 20, 10, 15, 30] },
  { id: 104, name: '李四', score: 65, status: '疲劳预警', statusClass: 'danger', shift: '早班', phone: '1380004', radarData: [85, 60, 20, 40, 50] },
]);

const alertLog = ref<AlertLog[]>([
  { id: 1, time: '10:32', plate: '京C·66666', type: '疲劳闭眼', typeClass: 'text-red' },
  { id: 2, time: '10:15', plate: '沪A·12345', type: '轻微超速', typeClass: 'text-orange' },
  { id: 3, time: '09:40', plate: '京C·66666', type: '打哈欠', typeClass: 'text-red' },
]);
const totalAlerts = computed(() => alertLog.value.length + 15);
const filteredDriverList = computed(() => driverList.value.filter(d => d.name.includes(searchDriver.value) || d.id.toString().includes(searchDriver.value)));

// --- 方法 ---
const changeView = (viewId: string) => {
  currentView.value = viewId;
  selectedDriver.value = null;
  nextTick(() => {
    if (viewId === 'map') initMap();
    if (viewId === 'dashboard') initCharts();
    if (viewId === 'drivers') handleDriverClick(driverList.value[3]);
  });
};

const toggleFullscreen = () => {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen();
    isFullscreen.value = true;
  } else {
    if (document.exitFullscreen) {
      document.exitFullscreen();
      isFullscreen.value = false;
    }
  }
};

const handleExport = () => {
  exportLoading.value = true;
  setTimeout(() => { exportLoading.value = false; ElMessage.success('数据导出成功'); }, 1500);
};

const handleAddDriver = () => {
  if(!newDriverForm.name) return;
  driverList.value.unshift({
    id: parseInt(newDriverForm.id || '999'), name: newDriverForm.name, score: 100, status: '离线', statusClass: 'info', shift: newDriverForm.shift, phone: newDriverForm.phone, radarData: [0,0,0,0,0]
  });
  showAddDriverDialog.value = false;
  ElMessage.success('录入成功');
};

const toggleStream = (car: Vehicle) => { car.isStreaming = !car.isStreaming; };
const getRiskColor = (risk: string) => risk === '高' ? '#ff4d4f' : '#1677ff';
const getScoreClass = (score: number) => score > 90 ? 'text-success' : (score < 80 ? 'text-danger' : 'text-warning');

// --- ECharts & Map ---
const trendChartRef = ref<HTMLElement | null>(null);
const radarChartRef = ref<HTMLElement | null>(null);
const mapPieChartRef = ref<HTMLElement | null>(null);
const personalRadarRef = ref<HTMLElement | null>(null);
const mapInstance = shallowRef<unknown>(null);
const charts: echarts.ECharts[] = [];

// 企业级配色方案
const chartTheme = {
  textStyle: { fontFamily: 'PingFang SC', color: '#8c8c8c' },
  color: ['#1677ff', '#52c41a', '#faad14', '#ff4d4f', '#722ed1']
};

const initMap = () => {
  AMapLoader.load({
    key: "8016ced5bb81acda049b98fb8abc58dd", version: "2.0", plugins: ['AMap.InfoWindow'],
  }).then((AMap) => {
    mapInstance.value = new AMap.Map("amap-container", {
      viewMode: "3D", zoom: 11, center: [116.397428, 39.90923], mapStyle: 'amap://styles/darkblue', // 保持深色地图以突出数据
    });
    activeVehicles.value.forEach(car => {
      const color = car.status === 'warning' ? '#ff4d4f' : (car.status === 'online' ? '#52c41a' : '#bfbfbf');
      const content = `<div style="width:14px;height:14px;background:${color};border-radius:50%;border:2px solid #fff;box-shadow:0 2px 4px rgba(0,0,0,0.3);"></div>`;
      // eslint-disable-next-line @typescript-eslint/no-explicit-any
      const marker = new AMap.Marker({ position: [car.lng, car.lat], content: content, offset: new AMap.Pixel(-7, -7), map: mapInstance.value as any });
      marker.on('click', () => openInfoWindow(AMap, mapInstance.value, car, marker.getPosition()));
    });
    initMapPieChart();
  });
};

const openInfoWindow = (AMap: any, map: any, car: Vehicle, pos: any) => {
  const content = `
    <div style="background:#fff;padding:12px;border-radius:4px;box-shadow:0 4px 12px rgba(0,0,0,0.15);color:#333;font-size:12px;min-width:180px;">
      <div style="font-weight:bold;color:#1677ff;margin-bottom:6px;font-size:14px;">${car.plate}</div>
      <div>驾驶员：${car.driver}</div>
      <div style="margin-top:4px;">状态：<span style="color:${car.status==='warning'?'#ff4d4f':'#52c41a'}">${car.status==='warning'?'疲劳预警':'正常行驶'}</span></div>
    </div>`;
  const info = new AMap.InfoWindow({ isCustom: true, content: content, offset: new AMap.Pixel(0, -20) });
  info.open(map, pos);
};

const initMapPieChart = () => {
  const el = mapPieChartRef.value as HTMLElement | null;
  if (!el) return;
  const chart = echarts.init(el);
  chart.setOption({
    ...chartTheme,
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 10 } },
    series: [{
      type: 'pie', radius: ['50%', '70%'], center: ['50%', '40%'], label: { show: false },
      data: [{ value: 3, name: '在线' }, { value: 4, name: '告警' }, { value: 1, name: '离线' }]
    }]
  });
  charts.push(chart);
};

const initCharts = () => {
  if (trendChartRef.value) {
    const c1 = echarts.init(trendChartRef.value as HTMLElement);
    c1.setOption({
      ...chartTheme,
      tooltip: { trigger: 'axis' },
      grid: { top: 30, right: 20, bottom: 20, left: 40, containLabel: true },
      xAxis: { type: 'category', data: ['00', '04', '08', '12', '16', '20'], axisLine: { lineStyle: { color: '#e5e5e5' } } },
      yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f0f0', type: 'dashed' } } },
      series: [{
        data: [2, 5, 12, 28, 15, 6], type: 'line', smooth: true, symbol: 'none',
        lineStyle: { width: 3, color: '#1677ff' },
        areaStyle: { color: new echarts.graphic.LinearGradient(0,0,0,1, [{offset:0, color:'rgba(22,119,255,0.2)'}, {offset:1, color:'rgba(22,119,255,0)'}]) }
      }]
    });
    charts.push(c1);
  }
  if (radarChartRef.value) {
    const c2 = echarts.init(radarChartRef.value as HTMLElement);
    c2.setOption({
      ...chartTheme,
      radar: {
        indicator: [{ name: '闭眼', max: 100 }, { name: '哈欠', max: 100 }, { name: '急刹', max: 100 }, { name: '偏离', max: 100 }, { name: '超速', max: 100 }],
        splitArea: { areaStyle: { color: ['#fff'] } }
      },
      series: [{
        type: 'radar',
        data: [
          { value: [80, 90, 20, 10, 30], name: '平均', itemStyle: { color: '#1677ff' } },
          { value: [85, 60, 20, 40, 50], name: '高危', itemStyle: { color: '#ff4d4f' } }
        ]
      }]
    });
    charts.push(c2);
  }
};

const handleDriverClick = (row: Driver) => {
  selectedDriver.value = row;
  nextTick(() => {
    const el = personalRadarRef.value as HTMLElement | null;
    if (el) {
      const c = echarts.init(el);
      c.setOption({
        ...chartTheme,
        radar: { indicator: [{name:'疲劳'},{name:'分心'},{name:'违规'},{name:'超速'},{name:'急刹'}] },
        series: [{ type: 'radar', data: [{ value: row.radarData, itemStyle: { color: '#faad14' }, areaStyle: { opacity: 0.3 } }] }]
      });
      charts.push(c);
    }
  });
};

let timer: number;
onMounted(() => {
  timer = window.setInterval(() => {
    const now = new Date();
    currentTime.value = now.toLocaleTimeString();
    activeVehicles.value.forEach(car => {
      if(car.status==='online') car.perclos = Math.random()*0.3;
      else if(car.status==='warning') car.perclos = 0.5 + Math.random()*0.4;
    });
  }, 1000);
  if (currentView.value === 'dashboard') initCharts();
  window.addEventListener('resize', () => charts.forEach(c => c.resize()));
});

onUnmounted(() => {
  clearInterval(timer);
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  ;(mapInstance.value as any)?.destroy();
  charts.forEach(c => c.dispose());
});
</script>

<style scoped>
/* --- 企业级主题变量 --- */
.app-layout {
  --sidebar-width: 240px;
  --header-height: 60px;
  --bg-dark: #001529; /* 深蓝侧边栏背景 */
  --bg-light: #f5f7fa; /* 内容区背景 */
  --text-main: #1f2937;
  --text-light: #6b7280;
  --primary-color: #1677ff;
  --danger-color: #ff4d4f;
  --success-color: #52c41a;
  --border-color: #e5e7eb;

  display: flex; height: 100vh; background-color: var(--bg-light); color: var(--text-main); font-family: 'PingFang SC', sans-serif;
}

/* 侧边栏 */
.sidebar { width: var(--sidebar-width); background-color: var(--bg-dark); display: flex; flex-direction: column; color: #fff; box-shadow: 2px 0 8px rgba(0,0,0,0.15); z-index: 10; }
.logo-container { height: var(--header-height); display: flex; align-items: center; padding: 0 24px; background: rgba(0,0,0,0.2); }
.logo-icon { font-size: 24px; color: var(--primary-color); margin-right: 12px; }
.logo-text .main-title { font-size: 18px; font-weight: bold; letter-spacing: 1px; }
.logo-text .sub-title { font-size: 11px; opacity: 0.7; }

.nav-menu { flex: 1; padding: 16px 0; }
.nav-item { display: flex; align-items: center; height: 50px; padding: 0 24px; cursor: pointer; color: rgba(255,255,255,0.65); transition: 0.3s; border-left: 3px solid transparent; }
.nav-item:hover, .nav-item.active { color: #fff; background: #1677ff1a; }
.nav-item.active { border-left-color: var(--primary-color); }
.nav-label { margin-left: 12px; font-size: 14px; }

.user-profile { padding: 16px 24px; display: flex; align-items: center; border-top: 1px solid rgba(255,255,255,0.1); }
.user-info { margin-left: 12px; flex: 1; }
.user-name { font-size: 14px; font-weight: 500; }
.user-role { font-size: 12px; opacity: 0.7; }
.logout-icon { cursor: pointer; opacity: 0.7; transition: 0.3s; }
.logout-icon:hover { opacity: 1; color: var(--danger-color); }

/* 主内容 */
.main-content { flex: 1; display: flex; flex-direction: column; overflow: hidden; background: #f0f2f5; }
.top-header { height: var(--header-height); background: #fff; display: flex; justify-content: space-between; align-items: center; padding: 0 24px; box-shadow: 0 1px 4px rgba(0,21,41,0.08); z-index: 5; }
.header-left .breadcrumb { font-size: 14px; color: #666; }
.crumb-current { color: #333; font-weight: 600; }
.separator { margin: 0 8px; color: #ccc; }

.header-right { display: flex; align-items: center; gap: 20px; }
.status-widget { display: flex; font-size: 13px; color: #666; background: #f5f7fa; padding: 4px 12px; border-radius: 4px; }
.status-item { display: flex; align-items: center; gap: 4px; }
.divider { width: 1px; height: 12px; background: #ddd; margin: 0 12px; }
.system-time { font-family: monospace; font-size: 16px; font-weight: 600; color: #333; }
.action-buttons { display: flex; gap: 12px; }
.icon-btn { width: 32px; height: 32px; border-radius: 4px; display: flex; align-items: center; justify-content: center; cursor: pointer; color: #666; transition: 0.3s; }
.icon-btn:hover { background: #f0f0f0; color: var(--primary-color); }

/* 视图容器 */
.view-viewport { flex: 1; padding: 16px; overflow-y: auto; position: relative; }
.view-viewport.is-fullscreen { padding: 0; }
.view-container { width: 100%; height: 100%; }

/* 卡片通用样式 */
.content-card { background: #fff; border-radius: 4px; padding: 16px; box-shadow: 0 1px 2px 0 rgba(0,0,0,0.03), 0 1px 6px -1px rgba(0,0,0,0.02); margin-bottom: 16px; }
.card-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 1px solid #f0f0f0; }
.card-header .title { font-size: 16px; font-weight: 600; color: #1f2937; border-left: 4px solid var(--primary-color); padding-left: 10px; }

/* Dashboard View */
.kpi-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 16px; }
.kpi-card { background: #fff; padding: 20px; border-radius: 4px; display: flex; align-items: center; box-shadow: 0 1px 3px rgba(0,0,0,0.05); }
.kpi-icon { width: 48px; height: 48px; border-radius: 8px; display: flex; align-items: center; justify-content: center; font-size: 24px; margin-right: 16px; }
.icon-bg-primary { background: #e6f4ff; color: #1677ff; }
.icon-bg-danger { background: #fff1f0; color: #ff4d4f; }
.icon-bg-success { background: #f6ffed; color: #52c41a; }
.icon-bg-warning { background: #fffbe6; color: #faad14; }
.kpi-content .label { color: #8c8c8c; font-size: 14px; }
.kpi-content .value { font-size: 24px; font-weight: bold; color: #1f2937; margin: 4px 0; }
.kpi-content .trend { font-size: 12px; display: flex; align-items: center; gap: 4px; }
.trend.up { color: #52c41a; } .trend.down { color: #ff4d4f; }

.chart-grid-layout { display: flex; gap: 16px; height: calc(100% - 130px); }
.grid-col-8 { flex: 2; } .grid-col-4 { flex: 1; }
.chart-canvas { width: 100%; height: 350px; }

/* Map View */
.map-wrapper { position: relative; width: 100%; height: 100%; border-radius: 4px; overflow: hidden; box-shadow: 0 2px 8px rgba(0,0,0,0.1); }
#amap-container { width: 100%; height: 100%; }
.map-stats-bar { position: absolute; top: 16px; left: 16px; background: rgba(255,255,255,0.95); padding: 12px 24px; border-radius: 4px; display: flex; gap: 20px; box-shadow: 0 2px 12px rgba(0,0,0,0.1); }
.stat-item .label { font-size: 12px; color: #999; }
.stat-item .value { font-size: 20px; font-weight: bold; }
.map-side-panel { position: absolute; top: 16px; right: 16px; width: 280px; display: flex; flex-direction: column; gap: 16px; }
.panel-card { background: rgba(255,255,255,0.95); padding: 16px; border-radius: 4px; box-shadow: 0 2px 12px rgba(0,0,0,0.1); }
.panel-card .card-title { font-weight: bold; margin-bottom: 12px; font-size: 14px; border-left: 3px solid var(--primary-color); padding-left: 8px; }
.chart-box { height: 150px; width: 100%; }
.mini-log-item { display: flex; justify-content: space-between; font-size: 12px; padding: 6px 0; border-bottom: 1px solid #f0f0f0; }
.mini-log-item .type.text-red { color: #ff4d4f; }

/* Monitor View */
.monitor-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 16px; }
.monitor-card { background: #fff; border-radius: 4px; overflow: hidden; box-shadow: 0 1px 3px rgba(0,0,0,0.1); }
.card-top { padding: 10px 16px; display: flex; justify-content: space-between; align-items: center; border-bottom: 1px solid #f0f0f0; background: #fafafa; }
.plate-number { font-weight: bold; color: #333; }
.video-area { height: 200px; background: #000; position: relative; }
.stream-bg { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; background: radial-gradient(circle, #333, #000); }
.warning-bg { background: radial-gradient(circle, #5c0011, #000); }
.face-frame { width: 80px; height: 100px; border: 2px dashed rgba(255,255,255,0.5); }
.stream-overlay { position: absolute; top: 10px; right: 10px; background: rgba(0,0,0,0.6); color: #fff; padding: 6px 10px; border-radius: 4px; font-size: 12px; }
.rec-status { position: absolute; bottom: 10px; left: 10px; color: #ff4d4f; font-size: 12px; animation: blink 1s infinite; }
.offline-placeholder { height: 100%; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #999; }
.card-actions { padding: 12px 16px; display: flex; justify-content: space-between; align-items: center; font-size: 13px; }

/* Drivers View */
.layout-row { display: flex; gap: 16px; height: 100%; }
.flex-1 { flex: 1; }
.side-col { width: 300px; display: flex; flex-direction: column; }
.mb-20 { margin-bottom: 20px; }
.ai-box { padding: 10px; background: #fffbe6; border: 1px solid #ffe58f; border-radius: 4px; }
.profile-info .info-row { padding: 8px 0; border-bottom: 1px dashed #eee; font-size: 14px; color: #555; }

/* Settings View */
.setting-wrapper { max-width: 800px; margin: 0 auto; }
.form-section h4 { margin: 20px 0 10px; color: #333; font-weight: 600; }
.form-tip { font-size: 12px; color: #999; margin-top: 4px; }
.form-footer { margin-top: 30px; }

/* Notification Drawer */
.notify-item { display: flex; align-items: flex-start; padding: 12px 20px; border-bottom: 1px solid #f0f0f0; }
.icon-box { width: 32px; height: 32px; border-radius: 50%; display: flex; align-items: center; justify-content: center; margin-right: 12px; font-size: 16px; }
.bg-danger-light { background: #fff1f0; } .bg-warning-light { background: #fffbe6; }
.n-title { font-weight: bold; font-size: 14px; color: #333; }
.n-desc { font-size: 12px; color: #999; margin-top: 4px; }

/* Utilities */
.text-primary { color: var(--primary-color); }
.text-danger { color: var(--danger-color); }
.text-success { color: var(--success-color); }
.text-warning { color: #faad14; }
.w-100 { width: 100%; } .mt-10 { margin-top: 10px; }
@keyframes blink { 0% { opacity: 1; } 50% { opacity: 0.5; } }
</style>
