<template>
  <el-container class="layout-container">
    <!-- 移动端顶部导航 -->
    <div class="mobile-nav" v-if="isMobile">
      <div class="mobile-nav-header">
        <el-icon :size="20" color="#409EFF"><DataAnalysis /></el-icon>
        <span class="mobile-logo-text">Excel 导入工具</span>
        <el-button text @click="mobileMenuOpen = !mobileMenuOpen">
          <el-icon :size="22"><Fold v-if="mobileMenuOpen" /><Expand v-else /></el-icon>
        </el-button>
      </div>
      <transition name="fade">
        <div v-if="mobileMenuOpen" class="mobile-menu-list">
          <div
            v-for="item in menuItems"
            :key="item.path"
            class="mobile-menu-item"
            :class="{ active: route.path === item.path }"
            @click="navigateTo(item.path)"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </div>
        </div>
      </transition>
    </div>

    <!-- 桌面端侧边栏 -->
    <el-aside v-if="!isMobile" width="220px" class="layout-aside">
      <div class="logo">
        <el-icon :size="24" color="#409EFF"><DataAnalysis /></el-icon>
        <span class="logo-text">Excel 导入工具</span>
      </div>
      <el-menu
        :default-active="route.path"
        router
        class="aside-menu"
        background-color="#1d1e2c"
        text-color="#a3a6ad"
        active-text-color="#409EFF"
      >
        <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header v-if="!isMobile" class="layout-header">
        <div class="header-left">
          <span class="page-title">{{ currentTitle }}</span>
        </div>
        <div class="header-right">
          <el-tag type="info" size="small">v1.0.0</el-tag>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view v-slot="{ Component }">
          <transition name="page-fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>

      <el-footer class="layout-footer" height="36px">
        <span>Excel Import Tool © 2024</span>
      </el-footer>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { DataAnalysis } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const menuItems = [
  { path: '/import', title: '数据导入', icon: 'Upload' },
  { path: '/tasks', title: '任务管理', icon: 'List' },
  { path: '/connections', title: '连接管理', icon: 'Connection' },
  { path: '/logs', title: '操作日志', icon: 'Document' },
]

const currentTitle = computed(() => {
  const item = menuItems.find((m) => m.path === route.path)
  return item ? item.title : ''
})

// 响应式检测
const isMobile = ref(false)
const mobileMenuOpen = ref(false)

function checkMobile() {
  isMobile.value = window.innerWidth <= 768
  if (!isMobile.value) mobileMenuOpen.value = false
}

function navigateTo(path) {
  router.push(path)
  mobileMenuOpen.value = false
}

onMounted(() => {
  checkMobile()
  window.addEventListener('resize', checkMobile)
})

onUnmounted(() => {
  window.removeEventListener('resize', checkMobile)
})
</script>

<style lang="scss" scoped>
.layout-container {
  height: 100vh;
}

/* 页面切换动画 */
.page-fade-enter-active,
.page-fade-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
}
.page-fade-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
.page-fade-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

/* 移动端导航 */
.mobile-nav {
  background: #1d1e2c;
  position: sticky;
  top: 0;
  z-index: 100;

  .mobile-nav-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 16px;
    gap: 8px;

    .mobile-logo-text {
      color: #fff;
      font-size: 15px;
      font-weight: 600;
      flex: 1;
    }
  }

  .mobile-menu-list {
    padding: 0 8px 8px;

    .mobile-menu-item {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 10px 16px;
      color: #a3a6ad;
      border-radius: 6px;
      cursor: pointer;
      transition: all 0.2s ease;
      font-size: 14px;

      &:hover, &.active {
        background: rgba(64, 158, 255, 0.15);
        color: #409EFF;
      }
    }
  }
}

.layout-aside {
  background: #1d1e2c;
  overflow-y: auto;
  border-right: none;

  .logo {
    height: 60px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.08);

    .logo-text {
      color: #fff;
      font-size: 16px;
      font-weight: 600;
    }
  }

  .aside-menu {
    border-right: none;

    .el-menu-item {
      height: 48px;
      line-height: 48px;
      margin: 4px 8px;
      border-radius: 6px;
      transition: all 0.2s ease;

      &.is-active {
        background: rgba(64, 158, 255, 0.15);
      }

      &:hover {
        background: rgba(255, 255, 255, 0.05);
      }
    }
  }
}

.layout-header {
  height: 60px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  z-index: 10;

  .page-title {
    font-size: 18px;
    font-weight: 600;
    color: #303133;
  }
}

.layout-main {
  background: #f5f7fa;
  padding: 24px;
  overflow-y: auto;
}

.layout-footer {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #909399;
  border-top: 1px solid #ebeef5;
}
</style>
