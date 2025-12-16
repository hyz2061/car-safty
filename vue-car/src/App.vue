<template>
  <div id="app" class="app-root">
    <router-view />
  </div>
</template>

<style>
/* 全局重置与全屏适配 */
html, body, #app {
  height: 100%;
  margin: 0;
}
/* 让根容器至少撑满视口 */
#app {
  min-height: 100vh;
}
</style>

<style scoped>
/* 全局布局样式（参考设计调整） */
.app-container {
  display: flex;
  height: 100vh;
  background-color: #f5f7fa;
}

.sidebar {
  width: 240px;
  background-color: #2d3a4b;
  color: #fff;
  display: flex;
  flex-direction: column;
}

.logo-area {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 20px;
  border-bottom: 1px solid #4a5a6f;
}

.logo-icon {
  width: 32px;
  height: 32px;
}

.logo-text {
  font-size: 18px;
  font-weight: bold;
}

.logo-text .sub {
  font-size: 12px;
  background: #409eff;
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
  padding: 15px 20px;
  cursor: pointer;
  transition: all 0.3s;
  color: #bfc6d4;
}

.menu-item:hover,
.menu-item.active {
  background-color: #263445;
  color: #fff;
  border-left: 4px solid #409eff;
}

.menu-icon {
  width: 18px;
  height: 18px;
}

.user-profile {
  padding: 20px;
  border-top: 1px solid #4a5a6f;
  display: flex;
  align-items: center;
  gap: 10px;
}

.avatar {
  width: 40px;
  height: 40px;
  background: #409eff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
}

.name {
  font-size: 14px;
  font-weight: bold;
}

.role {
  font-size: 12px;
  color: #bfc6d4;
}

.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.top-header {
  height: 60px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  border-bottom: 1px solid #eaecef;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.05);
}

.breadcrumb {
  font-size: 16px;
  font-weight: 600;
  color: #2d3a4b;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.view-container {
  padding: 20px;
  flex: 1;
  overflow-y: auto;
  background-color: #f5f7fa;
}
</style>
