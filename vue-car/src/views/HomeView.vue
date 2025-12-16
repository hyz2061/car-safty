<template>
  <div class="home container">
    <section class="hero">
      <div>
        <h1>欢迎使用 智驾护航 企业版</h1>
        <p class="lead">实时车辆监控、驾驶员管理与疲劳预警一站式面板。</p>
        <div class="actions">
          <router-link to="/dashboard" class="btn btn-primary">进入仪表盘</router-link>
          <router-link to="/about" class="btn btn-secondary">关于本系统</router-link>
        </div>
      </div>
      <div class="mini-chart card">
        <div class="chart-title">最近 7 天疲劳事件</div>
        <div ref="chartRef" class="echart" />
      </div>
    </section>

    <section class="quick-stats">
      <div class="card stat">
        <div class="num">{{ vehicles.length }}</div>
        <div class="label">车辆总数</div>
      </div>
      <div class="card stat">
        <div class="num">{{ onlineCount }}</div>
        <div class="label">在线车辆</div>
      </div>
      <div class="card stat">
        <div class="num">{{ drivers.length }}</div>
        <div class="label">驾驶员</div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import type { ECharts } from 'echarts'
import { computed } from 'vue'
import { useStore } from 'vuex'

const store = useStore()
const vehicles = computed(() => store.state.vehicles || [])
const drivers = computed(() => store.state.drivers || [])
const onlineCount = computed(() => vehicles.value.filter((v: Vehicle) => v.status === 'online').length)

// 小型占位数据（百分比）
import { onMounted, onBeforeUnmount, ref } from 'vue'
import * as echarts from 'echarts'

const data = [10, 40, 20, 60, 30, 70, 50]
const chartRef = ref<HTMLElement | null>(null)
let chart: echarts.ECharts | null = null

onMounted(() => {
  store.dispatch('loadInitialData')
  if (chartRef.value) {
    chart = echarts.init(chartRef.value)
    const option: echarts.EChartsOption = {
      xAxis: { type: 'category', data: ['1','2','3','4','5','6','7'] },
      yAxis: { type: 'value' },
      series: [{ type: 'bar', data }],
      grid: { left: 8, right: 8, top: 24, bottom: 24 }
    }
    chart.setOption(option)

    const onResize = () => chart && chart.resize()
    window.addEventListener('resize', onResize)

    // 使用类型断言代替 any，并附加 resize 回调
    if (chart) {
      ;(chart as ECharts & { __onResize?: () => void }).__onResize = onResize
    }
  }
})

onBeforeUnmount(() => {
  if (chart) {
    const chartWithCustomProp = chart as ECharts & { __onResize?: () => void }
    if (chartWithCustomProp.__onResize) {
      window.removeEventListener('resize', chartWithCustomProp.__onResize)
    }
    chart.dispose()
    chart = null
  }
})

</script>

<style scoped>
.home { padding: 24px 0; }
.hero { display:flex; gap:20px; align-items:center; justify-content:space-between; margin-bottom:18px; }
.hero h1 { margin:0 0 6px 0; }
.lead { color:#6b7280; margin-bottom:12px }
.actions { display:flex; gap:10px }
.mini-chart { width:320px; padding:12px; }
.echart { height:120px; }
.bars { display:flex; gap:6px; align-items:end; height:120px; }
.bar { width:30px; display:flex; flex-direction:column; align-items:center; }
.bar .fill { width:100%; background:linear-gradient(180deg,#60a5fa,#1e40af); border-radius:4px 4px 0 0; }
.bar .label { margin-top:6px; font-size:12px; color:#6b7280 }

.quick-stats { display:flex; gap:12px }
.card.stat { flex:1; background:#fff; padding:14px; border-radius:8px; box-shadow: var(--shadow); }
.card.stat .num { font-size:20px; font-weight:700 }
.card.stat .label { color:#6b7280; margin-top:6px }
</style>
