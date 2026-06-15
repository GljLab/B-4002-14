<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getAuthorPosts, submitForReview, deleteAuthorPost, cancelSchedule,
  discardRevision, createPreview, createBatchSchedule, updateScheduleWithTimezone,
} from '../api/posts'
import type { PostSummary, PageResponse, BatchScheduleRequest } from '../types'

const router = useRouter()
const posts = ref<PostSummary[]>([])
const loading = ref(false)
const activeStatus = ref('')
const searchTitle = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const selectedPosts = ref<number[]>([])
const batchDialogVisible = ref(false)
const scheduleDialogVisible = ref(false)
const schedulePostId = ref<number | null>(null)

const batchForm = ref<BatchScheduleRequest>({
  startDate: '',
  repeatIntervalDays: 1,
  timezone: 'Asia/Shanghai',
  publishTime: '09:00',
  postIds: [],
})

const scheduleForm = ref({
  scheduledAt: '',
  timezone: 'Asia/Shanghai',
})

const commonTimezones = [
  'Asia/Shanghai', 'Asia/Tokyo', 'Asia/Seoul', 'Asia/Singapore',
  'America/New_York', 'America/Chicago', 'America/Denver', 'America/Los_Angeles',
  'Europe/London', 'Europe/Paris', 'Europe/Berlin', 'Australia/Sydney',
]

const statusMap: Record<string, string> = {
  DRAFT: 'info',
  PENDING: 'warning',
  PUBLISHED: 'success',
  REJECTED: 'danger',
  SCHEDULED: '',
}

const statusLabel: Record<string, string> = {
  DRAFT: '草稿',
  PENDING: '待审核',
  PUBLISHED: '已发布',
  REJECTED: '已拒绝',
  SCHEDULED: '待上线',
}

async function loadPosts() {
  loading.value = true
  try {
    const params: { status?: string; page: number; size: number } = {
      page: currentPage.value,
      size: pageSize.value,
    }
    if (activeStatus.value) params.status = activeStatus.value
    const res: PageResponse<PostSummary> = await getAuthorPosts(params)
    posts.value = res.items
    total.value = res.total
  } catch {
    ElMessage.error('获取文章列表失败')
  } finally {
    loading.value = false
  }
}

function handleStatusChange() {
  currentPage.value = 1
  loadPosts()
}

function handlePageChange(page: number) {
  currentPage.value = page
  loadPosts()
}

function handleSizeChange(size: number) {
  pageSize.value = size
  currentPage.value = 1
  loadPosts()
}

function handleEdit(id: number) {
  router.push(`/author/posts/${id}/edit`)
}

async function handleSubmitReview(row: PostSummary) {
  try {
    await ElMessageBox.confirm('确定提交审核吗？提交后将无法修改。', '提交审核', {
      type: 'warning',
      confirmButtonText: '提交',
      cancelButtonText: '取消',
    })
    await submitForReview(row.id)
    ElMessage.success('已提交审核')
    await loadPosts()
  } catch {
    // cancelled or failed
  }
}

async function handleDelete(row: PostSummary) {
  try {
    await ElMessageBox.confirm('确定删除这篇文章吗？此操作不可恢复。', '确认删除', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
    await deleteAuthorPost(row.id)
    ElMessage.success('删除成功')
    await loadPosts()
  } catch {
    // cancelled or failed
  }
}

async function handleCancelSchedule(row: PostSummary) {
  try {
    await ElMessageBox.confirm('确定取消预约上线吗？', '取消预约', {
      type: 'warning',
      confirmButtonText: '取消预约',
      cancelButtonText: '返回',
    })
    await cancelSchedule(row.id)
    ElMessage.success('预约上线已取消')
    await loadPosts()
  } catch {
    // cancelled or failed
  }
}

async function handleDiscardRevision(row: PostSummary) {
  try {
    await ElMessageBox.confirm('确定丢弃修订版本吗？此操作不可恢复。', '丢弃修订', {
      type: 'warning',
      confirmButtonText: '丢弃',
      cancelButtonText: '取消',
    })
    await discardRevision(row.id)
    ElMessage.success('修订版本已丢弃')
    await loadPosts()
  } catch {
    // cancelled or failed
  }
}

async function handleCreatePreview(row: PostSummary) {
  try {
    const preview = await createPreview(row.id)
    const url = window.location.origin + preview.previewUrl
    await navigator.clipboard.writeText(url)
    ElMessage.success(`预览链接已复制，有效期至 ${dayjs(preview.expiresAt).format('YYYY-MM-DD HH:mm')}`)
  } catch {
    ElMessage.error('创建预览链接失败')
  }
}

function openBatchDialog() {
  if (selectedPosts.value.length === 0) {
    ElMessage.warning('请先选择文章')
    return
  }
  batchForm.value.postIds = [...selectedPosts.value]
  batchForm.value.startDate = dayjs().add(1, 'day').format('YYYY-MM-DD')
  batchDialogVisible.value = true
}

async function handleBatchSchedule() {
  try {
    await createBatchSchedule(batchForm.value)
    ElMessage.success('批量定时发布计划已创建')
    batchDialogVisible.value = false
    selectedPosts.value = []
    await loadPosts()
  } catch {
    ElMessage.error('创建批量计划失败')
  }
}

function openScheduleDialog(postId: number) {
  schedulePostId.value = postId
  scheduleForm.value.scheduledAt = dayjs().add(1, 'day').format('YYYY-MM-DDTHH:mm')
  scheduleForm.value.timezone = 'Asia/Shanghai'
  scheduleDialogVisible.value = true
}

async function handleUpdateSchedule() {
  if (!schedulePostId.value) return
  try {
    await updateScheduleWithTimezone(schedulePostId.value, {
      scheduledAt: scheduleForm.value.scheduledAt,
      timezone: scheduleForm.value.timezone,
    })
    ElMessage.success('预约上线时间已更新')
    scheduleDialogVisible.value = false
    await loadPosts()
  } catch {
    ElMessage.error('更新预约时间失败')
  }
}

function handleSelectionChange(rows: PostSummary[]) {
  selectedPosts.value = rows
    .filter(r => r.status === 'DRAFT' || r.status === 'REJECTED')
    .map(r => r.id)
}

function canEdit(status: string, isRevision: boolean) {
  if (isRevision) return status === 'DRAFT' || status === 'REJECTED'
  return status === 'DRAFT' || status === 'REJECTED' || status === 'PUBLISHED'
}

function canSubmit(status: string) {
  return status === 'DRAFT' || status === 'REJECTED'
}

function canDelete(status: string) {
  return status === 'DRAFT' || status === 'REJECTED'
}

function canPreview(status: string) {
  return status === 'DRAFT' || status === 'REJECTED' || status === 'PENDING' || status === 'SCHEDULED'
}

watch(searchTitle, () => {
  currentPage.value = 1
  loadPosts()
})

onMounted(loadPosts)
</script>

<template>
  <div class="view-shell author-shell">
    <header class="author-header">
      <h1>我的文章</h1>
      <p class="author-subtitle">管理你发布的所有文章。</p>
    </header>

    <el-card class="panel-card">
      <template #header>
        <div class="panel-title-wrap">
          <strong class="panel-title">文章列表</strong>
          <div class="header-actions">
            <el-button type="warning" :disabled="selectedPosts.length === 0" @click="openBatchDialog">
              批量定时发布 ({{ selectedPosts.length }})
            </el-button>
            <el-button type="primary" @click="router.push('/author/posts/create')">新建文章</el-button>
          </div>
        </div>
      </template>

      <div class="filter-bar">
        <el-radio-group v-model="activeStatus" @change="handleStatusChange">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="DRAFT">草稿</el-radio-button>
          <el-radio-button value="PENDING">待审核</el-radio-button>
          <el-radio-button value="PUBLISHED">已发布</el-radio-button>
          <el-radio-button value="REJECTED">已拒绝</el-radio-button>
          <el-radio-button value="SCHEDULED">待上线</el-radio-button>
        </el-radio-group>
        <el-input
          v-model="searchTitle"
          placeholder="搜索标题"
          clearable
          style="max-width: 240px"
        />
      </div>

      <el-table
        class="admin-table"
        v-loading="loading"
        :data="posts"
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="40" :selectable="(row: PostSummary) => row.status === 'DRAFT' || row.status === 'REJECTED'" />
        <el-table-column prop="title" label="标题" min-width="180">
          <template #default="scope">
            {{ scope.row.title }}
            <el-tag v-if="scope.row.revision" size="small" type="warning" style="margin-left: 4px">修订</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="scope">
            <el-tag :type="(statusMap[scope.row.status] as any)" size="small">
              {{ statusLabel[scope.row.status] || scope.row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="分类" min-width="120">
          <template #default="scope">
            <el-tag v-if="scope.row.categoryPath" size="small">{{ scope.row.categoryPath }}</el-tag>
            <span v-else class="meta">未分类</span>
          </template>
        </el-table-column>
        <el-table-column label="预约上线" width="160">
          <template #default="scope">
            <span v-if="scope.row.scheduledAt">{{ dayjs(scope.row.scheduledAt).format('YYYY-MM-DD HH:mm') }}</span>
            <span v-else class="meta">--</span>
          </template>
        </el-table-column>
        <el-table-column label="修订" width="80" align="center">
          <template #default="scope">
            <el-icon v-if="scope.row.hasRevision" color="#eab308"><i class="el-icon-edit" /></el-icon>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="160">
          <template #default="scope">
            {{ dayjs(scope.row.createdAt).format('YYYY-MM-DD HH:mm') }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="380" fixed="right">
          <template #default="scope">
            <el-button
              v-if="canEdit(scope.row.status, scope.row.revision)"
              class="action-btn"
              type="primary"
              link
              @click="handleEdit(scope.row.id)"
            >
              {{ scope.row.status === 'PUBLISHED' ? '修订' : '编辑' }}
            </el-button>
            <el-button
              v-if="canSubmit(scope.row.status)"
              class="action-btn"
              type="warning"
              link
              @click="handleSubmitReview(scope.row)"
            >
              提交审核
            </el-button>
            <el-button
              v-if="scope.row.status === 'REJECTED' || scope.row.status === 'PENDING'"
              class="action-btn"
              type="info"
              link
              @click="router.push(`/author/posts/${scope.row.id}/review-feedback`)"
            >
              审查反馈
            </el-button>
            <el-button
              v-if="scope.row.status === 'SCHEDULED'"
              class="action-btn"
              type="primary"
              link
              @click="openScheduleDialog(scope.row.id)"
            >
              修改时间
            </el-button>
            <el-button
              v-if="scope.row.status === 'SCHEDULED'"
              class="action-btn"
              type="info"
              link
              @click="handleCancelSchedule(scope.row)"
            >
              取消预约
            </el-button>
            <el-button
              v-if="canPreview(scope.row.status)"
              class="action-btn"
              type=""
              link
              @click="handleCreatePreview(scope.row)"
            >
              预览链接
            </el-button>
            <el-button
              v-if="scope.row.hasRevision && scope.row.status === 'PUBLISHED'"
              class="action-btn"
              type="danger"
              link
              @click="handleDiscardRevision(scope.row)"
            >
              丢弃修订
            </el-button>
            <el-button
              v-if="canDelete(scope.row.status)"
              class="action-btn"
              type="danger"
              link
              @click="handleDelete(scope.row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-row" v-if="total > 0">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-dialog v-model="batchDialogVisible" title="批量定时发布" width="560px">
      <el-form label-width="100px">
        <el-form-item label="计划名称">
          <el-input v-model="batchForm.name" placeholder="可选，如「每日更新计划」" />
        </el-form-item>
        <el-form-item label="开始日期" required>
          <el-input v-model="batchForm.startDate" type="date" />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-input v-model="batchForm.endDate" type="date" placeholder="可选" />
        </el-form-item>
        <el-form-item label="发布间隔">
          <el-input-number v-model="batchForm.repeatIntervalDays" :min="1" :max="30" />
          <span style="margin-left: 8px; color: var(--color-text-3)">天/篇</span>
        </el-form-item>
        <el-form-item label="或Cron表达式">
          <el-input v-model="batchForm.cronExpression" placeholder="如: 0 0 9 ? * MON,WED,FRI" />
        </el-form-item>
        <el-form-item label="发布时间">
          <el-input v-model="batchForm.publishTime" type="time" />
        </el-form-item>
        <el-form-item label="目标时区">
          <el-select v-model="batchForm.timezone" filterable>
            <el-option v-for="tz in commonTimezones" :key="tz" :label="tz" :value="tz" />
          </el-select>
        </el-form-item>
        <el-form-item label="已选文章">
          <el-tag>{{ batchForm.postIds.length }} 篇</el-tag>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleBatchSchedule">确认创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="scheduleDialogVisible" title="修改预约上线时间" width="460px">
      <el-form label-width="100px">
        <el-form-item label="发布时间" required>
          <el-input v-model="scheduleForm.scheduledAt" type="datetime-local" />
        </el-form-item>
        <el-form-item label="目标时区">
          <el-select v-model="scheduleForm.timezone" filterable>
            <el-option v-for="tz in commonTimezones" :key="tz" :label="tz" :value="tz" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scheduleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleUpdateSchedule">确认修改</el-button>
      </template>
    </el-dialog>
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

.header-actions {
  display: flex;
  gap: var(--space-2);
}

.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
  flex-wrap: wrap;
}

.action-btn {
  font-weight: 580;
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
