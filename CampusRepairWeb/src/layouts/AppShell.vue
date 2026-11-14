<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Bell,
  DataBoard,
  Document,
  Grid,
  HomeFilled,
  List,
  Notebook,
  Setting,
  Tools,
} from '@element-plus/icons-vue'

import AppSidebar from '@/components/AppSidebar.vue'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const authStore = useAuthStore()

const roleLabel = computed(() => {
  if (authStore.role === 'SUPER_ADMIN') return '一级管理员'
  if (authStore.role === 'ADMIN') return '二级管理员'
  if (authStore.role === 'WORKER') return '维修员'
  return '学生'
})

/** 数据总览按「数据大屏」呈现：整页不滚动，内容自适应铺满一屏 */
const isScreenRoute = computed(() => route.path.startsWith('/screen'))

const menus = computed(() => [
  {
    title: '学生服务',
    items: [
      {
        label: '我要报修',
        path: '/student/home',
        icon: HomeFilled,
        roles: ['STUDENT'],
      },
      {
        label: '我的工单',
        path: '/student/tickets',
        icon: List,
        roles: ['STUDENT'],
      },
      {
        label: '公告通知',
        path: '/student/notices',
        icon: Bell,
        roles: ['STUDENT'],
      },
    ],
  },
  {
    title: '维修工作台',
    items: [
      {
        label: '今日任务',
        path: '/worker/workbench',
        icon: Tools,
        roles: ['WORKER'],
      },
      {
        label: '维修工单',
        path: '/worker/tickets',
        icon: List,
        roles: ['WORKER'],
      },
    ],
  },
  {
    title: '后台管理',
    items: [
      {
        label: '管理首页',
        path: '/admin/dashboard',
        icon: Setting,
        roles: ['ADMIN'],
      },
      {
        label: '工单管理',
        path: '/admin/tickets',
        icon: Document,
        roles: ['ADMIN'],
      },
      {
        label: '基础数据',
        path: '/admin/base-data',
        icon: Grid,
        roles: ['SUPER_ADMIN'],
      },
      {
        label: '维修知识库',
        path: '/admin/rag',
        icon: Notebook,
        roles: ['ADMIN'],
      },
      {
        label: '数据总览',
        path: '/screen/overview',
        icon: DataBoard,
        roles: ['ADMIN'],
      },
    ],
  },
])

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<template>
  <div class="shell" :class="{ 'shell--collapsed': appStore.sidebarCollapsed, 'shell--screen': isScreenRoute }">
    <AppSidebar
      :collapsed="appStore.sidebarCollapsed"
      :menus="menus"
      :current-path="route.path"
      :role="authStore.role"
      @toggle="appStore.toggleSidebar()"
    />
    <div class="shell__main">
      <header class="shell__header">
        <div>
          <p class="shell__eyebrow">Campus Repair</p>
          <h1>{{ route.meta.title }}</h1>
        </div>
        <div class="shell__actions">
          <el-dropdown>
            <span class="shell__user">
              {{ authStore.displayName }}
              <small>{{ roleLabel }}</small>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="handleLogout">
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main class="shell__content">
        <router-view />
      </main>
    </div>
  </div>
</template>
