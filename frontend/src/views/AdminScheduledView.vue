<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import dayjs from 'dayjs'
import utc from 'dayjs/plugin/utc'
import timezone from 'dayjs/plugin/timezone'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getScheduledTasks, forcePublishScheduled, adminCancelSchedule, getScheduleStats } from '../api/posts'
import type { ScheduledTaskDTO, PageResponse, ScheduleStatsDTO } from '../types'

dayjs.extend(utc)
dayjs.extend(timezone)

const tasks = ref<ScheduledTaskDTO[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const loading = ref(false)
const stats = ref<ScheduleStatsDTO | null>(null)
const now = ref(dayjs())
let timer: ReturnType<typeof setInterval> | null = null

async function loadTasks() {
  loading.value = true
  try {
    const res: PageResponse<ScheduledTaskDTO> = await getScheduledTasks(page.value, size.value)
    tasks.value = res.items
    total.value = res.total
  } catch {
    ElMessage.error('获取预约上线任务失败')
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  try {
    stats.value = await getScheduleStats()
  } catch {
    // silent
  }
}

function handlePageChange(p: number) {
  page.value = p
  loadTasks()
}

function getCountdown(scheduledAt: string): string {
  const target = dayjs(scheduledAt)
  const diff = target.diff(now.value)
  if (diff <= 0) return '即将执行'
  const hours = Math.floor(diff / 3600000)
  const minutes = Math.floor((diff % 3600000) / 60000)
  const seconds = Math.floor((diff % 60000) / 1000)
  if (hours > 24) {
    const days = Math.floor(hours / 24)
    return `${days}天${hours % 24}时`
  }
  return `${hours}时${minutes}分${seconds}秒`
}

function getStatusInfo(task: ScheduledTaskDTO) {
  if (task.retryCount > 0 && task.retryCount < 3) {
    return { label: `重试中(${task.retryCount}/3)`, type: 'warning' }
  }
  if (task.status === 'SCHEDULED') {
    const diff = dayjs(task.scheduledAt).diff(now.value)
    if (diff <= 0) return { label: '执行中', type: '' }
    return { label: '等待中', type: 'info' }
  }
  return { label: task.status, type: 'info' }
}

function formatWithTimezone(scheduledAt: string, tz: string | null): string {
  if (tz) {
    try {
      return dayjs(scheduledAt).tz(tz).format('YYYY-MM-DD HH:mm') + ` (${tz})`
    } catch {
      return dayjs(scheduledAt).format('YYYY-MM-DD HH:mm')
    }
  }
  return dayjs(scheduledAt).format('YYYY-MM-DD HH:mm')
}

async function handleForcePublish(task: ScheduledTaskDTO) {
  try {
    await ElMessageBox.confirm('确定立即发布该文章吗？', '强制发布', {
      type: 'warning',
      confirmButtonText: '确认发布',
      cancelButtonText: '取消',
    })
    await forcePublishScheduled(task.postId)
    ElMessage.success('文章已强制发布')
    await loadTasks()
    await loadStats()
  } catch {
    // cancelled or failed
  }
}

async function handleCancelSchedule(task: ScheduledTaskDTO) {
  try {
    await ElMessageBox.confirm('确定取消该文章的预约上线吗？', '取消预约', {
      type: 'warning',
      confirmButtonText: '取消预约',
      cancelButtonText: '返回',
    })
    await adminCancelSchedule(task.postId)
    ElMessage.success('预约上线已取消')
    await loadTasks()
    await loadStats()
  } catch {
    // cancelled or failed
  }
}

onMounted(() => {
  loadTasks()
  loadStats()
  timer = setInterval(() => {
    now.value = dayjs()
  }, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <div class="view-shell admin-shell">
    <header class="admin-header">
      <h1>预约上线管理</h1>
      <p class="admin-subtitle">查看和管理所有待执行的预约上线任务。</p>
    </header>

    <div v-if="stats" class="stat-cards">
      <el-card class="stat-card" shadow="hover">
        <el-statistic title="总执行次数" :value="stats.totalTasks" />
      </el-card>
      <el-card class="stat-card stat-success" shadow="hover">
        <el-statistic title="成功次数" :value="stats.successCount" />
      </el-card>
      <el-card class="stat-card stat-fail" shadow="hover">
        <el-statistic title="失败次数" :value="stats.failedCount" />
      </el-card>
      <el-card class="stat-card stat-rate" shadow="hover">
        <el-statistic title="成功率" :value="stats.successRate" :precision="1" suffix="%" />
      </el-card>
    </div>

    <div v-if="stats && stats.failureReasons.length > 0" class="failure-reasons">
      <el-card class="panel-card">
        <template #header>
          <strong class="panel-title">失败原因分析</strong>
        </template>
        <el-table :data="stats.failureReasons" size="small" stripe>
          <el-table-column prop="reason" label="错误信息" min-width="300" />
          <el-table-column prop="count" label="次数" width="100" align="center" />
        </el-table>
      </el-card>
    </div>

    <el-card class="panel-card">
      <template #header>
        <div class="panel-title-wrap">
          <strong class="panel-title">预约上线任务列表</strong>
        </div>
      </template>

      <el-table class="admin-table" v-loading="loading" :data="tasks" stripe>
        <el-table-column prop="title" label="文章标题" min-width="180" />
        <el-table-column prop="authorName" label="作者" width="100" />
        <el-table-column label="预约上线时间" width="200">
          <template #default="{ row }">
            <div>{{ formatWithTimezone(row.scheduledAt, row.timezone) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="倒计时" width="140">
          <template #default="{ row }">
            <span :class="{ 'countdown-urgent': dayjs(row.scheduledAt).diff(now) < 3600000 }">
              {{ getCountdown(row.scheduledAt) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isRevision" size="small" type="warning">修订版</el-tag>
            <el-tag v-else size="small" type="info">新文章</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="130" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="(getStatusInfo(row).type as any)">
              {{ getStatusInfo(row).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="重试" width="80" align="center">
          <template #default="{ row }">
            <span v-if="row.retryCount > 0" class="retry-badge">{{ row.retryCount }}/3</span>
            <span v-else class="meta">--</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="center">
          <template #default="{ row }">
            <el-button type="success" size="small" link @click="handleForcePublish(row)">立即发布</el-button>
            <el-button type="danger" size="small" link @click="handleCancelSchedule(row)">取消预约</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total > size" class="pagination-row" style="margin-top: 16px">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          layout="prev, pager, next"
          background
          @current-change="handlePageChange"
        />
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.admin-header h1 {
  margin: 0;
  font-size: clamp(28px, 3.4vw, 34px);
  line-height: 1.2;
}

.admin-subtitle {
  margin: var(--space-2) 0 0;
  color: var(--color-text-3);
  font-size: 15px;
  line-height: 1.65;
}

.stat-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: var(--space-3);
  margin-bottom: var(--space-4);
}

.stat-card {
  border-radius: var(--radius-md);
  border: 1px solid rgba(180, 201, 228, 0.72);
}

.stat-success :deep(.el-statistic__number) { color: #16a34a; }
.stat-fail :deep(.el-statistic__number) { color: #ef4444; }
.stat-rate :deep(.el-statistic__number) { color: #2d6df6; }

.failure-reasons {
  margin-bottom: var(--space-4);
}

.panel-card {
  width: 100%;
  border: 1px solid rgba(180, 201, 228, 0.72);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-sm);
}

.panel-title-wrap {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
  flex-wrap: wrap;
}

.panel-title {
  font-size: 16px;
  font-weight: 650;
  color: var(--color-text-1);
}

.countdown-urgent {
  color: #ef4444;
  font-weight: 600;
}

.retry-badge {
  color: #eab308;
  font-weight: 600;
  font-size: 12px;
}

.meta {
  color: var(--color-text-3);
  font-size: 13px;
}

.pagination-row {
  display: flex;
  justify-content: center;
  padding: 6px;
  margin-top: var(--space-3);
}
</style>
