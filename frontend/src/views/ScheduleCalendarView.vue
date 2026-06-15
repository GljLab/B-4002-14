<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { ElMessage } from 'element-plus'
import { getScheduleCalendar } from '../api/posts'
import type { ScheduleCalendarDTO, CalendarItemDTO } from '../types'

const currentYear = ref(dayjs().year())
const currentMonth = ref(dayjs().month() + 1)
const calendarItems = ref<CalendarItemDTO[]>([])
const loading = ref(false)

const monthNames = ['一月', '二月', '三月', '四月', '五月', '六月', '七月', '八月', '九月', '十月', '十一月', '十二月']

const calendarDays = computed(() => {
  const firstDay = dayjs(`${currentYear.value}-${String(currentMonth.value).padStart(2, '0')}-01`)
  const daysInMonth = firstDay.daysInMonth()
  const startDow = firstDay.day()

  const days: (number | null)[] = []
  for (let i = 0; i < startDow; i++) {
    days.push(null)
  }
  for (let d = 1; d <= daysInMonth; d++) {
    days.push(d)
  }
  return days
})

function getItemsForDay(day: number | null): CalendarItemDTO[] {
  if (day === null) return []
  const dateStr = `${currentYear.value}-${String(currentMonth.value).padStart(2, '0')}-${String(day).padStart(2, '0')}`
  return calendarItems.value.filter(item => item.scheduledAt.startsWith(dateStr))
}

async function loadCalendar() {
  loading.value = true
  try {
    const data: ScheduleCalendarDTO = await getScheduleCalendar(currentYear.value, currentMonth.value)
    calendarItems.value = data.items
  } catch {
    ElMessage.error('获取日历数据失败')
  } finally {
    loading.value = false
  }
}

function prevMonth() {
  if (currentMonth.value === 1) {
    currentMonth.value = 12
    currentYear.value--
  } else {
    currentMonth.value--
  }
  loadCalendar()
}

function nextMonth() {
  if (currentMonth.value === 12) {
    currentMonth.value = 1
    currentYear.value++
  } else {
    currentMonth.value++
  }
  loadCalendar()
}

function goToday() {
  currentYear.value = dayjs().year()
  currentMonth.value = dayjs().month() + 1
  loadCalendar()
}

onMounted(loadCalendar)
</script>

<template>
  <div class="view-shell author-shell">
    <header class="author-header">
      <h1>发布日历</h1>
      <p class="author-subtitle">可视化查看未来一个月的发布计划。</p>
    </header>

    <el-card class="panel-card" v-loading="loading">
      <template #header>
        <div class="panel-title-wrap">
          <strong class="panel-title">发布日历视图</strong>
          <div class="calendar-nav">
            <el-button size="small" @click="prevMonth">&lt;</el-button>
            <span class="month-label">{{ currentYear }}年 {{ monthNames[currentMonth - 1] }}</span>
            <el-button size="small" @click="nextMonth">&gt;</el-button>
            <el-button size="small" type="primary" @click="goToday">今天</el-button>
          </div>
        </div>
      </template>

      <div class="calendar-grid">
        <div class="calendar-header" v-for="d in ['日', '一', '二', '三', '四', '五', '六']" :key="d">{{ d }}</div>
        <div
          v-for="(day, idx) in calendarDays"
          :key="idx"
          class="calendar-cell"
          :class="{ 'empty-cell': day === null, 'today-cell': day === dayjs().date() && currentMonth === dayjs().month() + 1 && currentYear === dayjs().year() }"
        >
          <div v-if="day !== null" class="cell-content">
            <span class="day-number">{{ day }}</span>
            <div class="cell-items">
              <div
                v-for="item in getItemsForDay(day)"
                :key="item.postId"
                class="calendar-item"
                :class="{ 'item-scheduled': item.status === 'SCHEDULED', 'item-published': item.status === 'PUBLISHED' }"
                :title="`${item.title} - ${dayjs(item.scheduledAt).format('HH:mm')} (${item.status})`"
              >
                <span class="item-time">{{ dayjs(item.scheduledAt).format('HH:mm') }}</span>
                <span class="item-title">{{ item.title }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="legend">
        <span class="legend-item"><span class="legend-dot scheduled-dot"></span>等待发布</span>
        <span class="legend-item"><span class="legend-dot published-dot"></span>已发布</span>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.author-header h1 {
  margin: 0;
  font-size: clamp(28px, 3.4vw, 34px);
  line-height: 1.2;
}

.author-subtitle {
  margin: var(--space-2) 0 0;
  color: var(--color-text-3);
  font-size: 15px;
  line-height: 1.65;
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

.calendar-nav {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.month-label {
  font-weight: 600;
  min-width: 100px;
  text-align: center;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 1px;
  background: rgba(180, 201, 228, 0.3);
  border-radius: var(--radius-sm);
  overflow: hidden;
}

.calendar-header {
  background: var(--color-bg-1);
  padding: 8px;
  text-align: center;
  font-weight: 600;
  font-size: 13px;
  color: var(--color-text-2);
}

.calendar-cell {
  background: #fff;
  min-height: 100px;
  padding: 4px;
}

.empty-cell {
  background: var(--color-bg-1);
  min-height: auto;
}

.today-cell {
  background: rgba(45, 109, 246, 0.04);
}

.day-number {
  font-size: 12px;
  color: var(--color-text-3);
  font-weight: 500;
}

.cell-content {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.cell-items {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.calendar-item {
  padding: 2px 4px;
  border-radius: 3px;
  font-size: 11px;
  line-height: 1.4;
  cursor: default;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-scheduled {
  background: rgba(6, 182, 212, 0.12);
  color: #0891b2;
}

.item-published {
  background: rgba(22, 163, 74, 0.12);
  color: #16a34a;
}

.item-time {
  font-weight: 600;
  margin-right: 4px;
}

.item-title {
  font-weight: 400;
}

.legend {
  display: flex;
  gap: var(--space-4);
  margin-top: var(--space-3);
  padding-top: var(--space-3);
  border-top: 1px solid rgba(180, 201, 228, 0.3);
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--color-text-2);
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  display: inline-block;
}

.scheduled-dot {
  background: #06b6d4;
}

.published-dot {
  background: #16a34a;
}
</style>
