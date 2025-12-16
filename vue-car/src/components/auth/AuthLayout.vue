<template>
  <div class="auth-container">
    <div class="container">
      <!-- 左侧信息面板 -->
      <div class="left-panel">
        <div class="panel-content">
          <div class="logo">
            <i class="fas fa-road"></i>
            <h1>疲劳驾驶管理系统</h1>
          </div>

          <div class="content">
            <h2>保障驾驶员安全，提升企业运营效率</h2>
            <p>专业的企业级疲劳驾驶监控与管理系统，实时监测驾驶员状态，降低事故风险，确保运输安全。</p>

            <div class="features">
              <div class="feature">
                <i class="fas fa-shield-alt"></i>
                <span>实时疲劳监测与预警</span>
              </div>
              <div class="feature">
                <i class="fas fa-chart-line"></i>
                <span>驾驶行为分析与报告</span>
              </div>
              <div class="feature">
                <i class="fas fa-bell"></i>
                <span>智能提醒与干预系统</span>
              </div>
              <div class="feature">
                <i class="fas fa-users"></i>
                <span>多层级企业管理</span>
              </div>
            </div>
          </div>
        </div>

        <div class="alert alert-warning">
          <i class="fas fa-exclamation-triangle"></i>
          <div>疲劳驾驶是导致交通事故的重要原因之一。请确保您的驾驶员得到充分休息。</div>
        </div>
      </div>

      <!-- 右侧表单面板 -->
      <div class="right-panel">
        <slot></slot>
      </div>
    </div>
  </div>
</template>

<script lang="ts">
export default {
  name: 'AuthLayout'
}
</script>


<style scoped>
.auth-container {
  background: linear-gradient(135deg, var(--primary) 0%, var(--primary-light) 100%);
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px;
}

.container {
  width: 100%;
  max-width: 1200px;
  display: flex;
  background: white;
  border-radius: var(--radius);
  overflow: hidden;
  box-shadow: var(--shadow);
  min-height: 80vh;
}

.left-panel {
  flex: 1;
  background: linear-gradient(rgba(26, 54, 93, 0.9), rgba(26, 54, 93, 0.9)), url('https://images.unsplash.com/photo-1558618666-fcd25c85cd64?ixlib=rb-4.0.3&ixid=M3wxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8fA%3D%3D&auto=format&fit=crop&w=1000&q=80') center/cover;
  color: white;
  padding: 40px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.panel-content {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.logo {
  display: flex;
  align-items: center;
  margin-bottom: 30px;
}

.logo i {
  font-size: 32px;
  margin-right: 10px;
  color: var(--secondary);
}

.logo h1 {
  font-size: 24px;
  font-weight: 700;
}

.content {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.content h2 {
  font-size: 32px;
  margin-bottom: 20px;
  line-height: 1.2;
}

.content p {
  font-size: 16px;
  line-height: 1.6;
  margin-bottom: 20px;
  opacity: 0.9;
}

.features {
  margin-top: 30px;
}

.feature {
  display: flex;
  align-items: center;
  margin-bottom: 15px;
}

.feature i {
  color: var(--secondary);
  margin-right: 10px;
  font-size: 18px;
}

.alert {
  padding: 12px 15px;
  border-radius: var(--radius);
  display: flex;
  align-items: center;
}

.alert-warning {
  background-color: rgba(245, 158, 11, 0.1);
  border-left: 4px solid var(--warning);
  color: white;
}

.alert i {
  margin-right: 10px;
  font-size: 18px;
}

.right-panel {
  flex: 1;
  padding: 40px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background-color: var(--light);
  position: relative;
  overflow-y: auto;
}

@media (max-width: 768px) {
  .container {
    flex-direction: column;
  }

  .left-panel {
    padding: 30px 20px;
  }

  .right-panel {
    padding: 30px 20px;
  }
}
</style>
