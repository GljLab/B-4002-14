import { http } from './http'
import type {
  PageResponse,
  PostSummary,
  PostDetail,
  CreatePostPayload,
  UpdatePostPayload,
  AuthorStatsDTO,
  AuthorDTO,
  UpdateProfilePayload,
  ChangePasswordPayload,
  RevisionDiffDTO,
  ScheduledTaskDTO,
  ScheduledTaskLogDTO,
  PostPreviewDTO,
  BatchScheduleDTO,
  BatchScheduleRequest,
  ScheduleStatsDTO,
  ScheduleCalendarDTO,
  UpdateScheduleRequest,
} from '../types'

export async function getPublicPosts(
  page = 1,
  size = 10,
  categoryId?: number | null,
  keywordId?: number | null,
  authorId?: number | null,
): Promise<PageResponse<PostSummary>> {
  const params: Record<string, unknown> = { page, size }
  if (categoryId != null) params.categoryId = categoryId
  if (keywordId != null) params.keywordId = keywordId
  if (authorId != null) params.authorId = authorId
  const { data } = await http.get<PageResponse<PostSummary>>('/posts', { params })
  return data
}

export async function getPostDetail(id: number): Promise<PostDetail> {
  const { data } = await http.get<PostDetail>(`/posts/${id}`)
  return data
}

export async function getAdminPostDetail(id: number): Promise<PostDetail> {
  const { data } = await http.get<PostDetail>(`/admin/posts/${id}`)
  return data
}

export async function getAuthorPostDetail(id: number): Promise<PostDetail> {
  const { data } = await http.get<PostDetail>(`/author/posts/${id}`)
  return data
}

export async function getMyPosts(): Promise<PostSummary[]> {
  const { data } = await http.get<PostSummary[]>('/admin/posts/mine')
  return data
}

export async function createPost(payload: CreatePostPayload): Promise<PostDetail> {
  const { data } = await http.post<PostDetail>('/admin/posts', payload)
  return data
}

export async function updatePost(id: number, payload: UpdatePostPayload): Promise<PostDetail> {
  const { data } = await http.put<PostDetail>(`/admin/posts/${id}`, payload)
  return data
}

export async function deletePost(id: number): Promise<void> {
  await http.delete(`/admin/posts/${id}`)
}

export async function batchUpdateCategory(postIds: number[], categoryId: number): Promise<void> {
  await http.put('/admin/posts/batch/category', { postIds, categoryId })
}

export async function batchAddKeywords(postIds: number[], keywords: string[]): Promise<void> {
  await http.post('/admin/posts/batch/keywords', { postIds, keywords })
}

export async function getAuthorPosts(params: { status?: string; page?: number; size?: number }): Promise<PageResponse<PostSummary>> {
  const { data } = await http.get<PageResponse<PostSummary>>('/author/posts', { params })
  return data
}

export async function createAuthorPost(payload: CreatePostPayload): Promise<PostDetail> {
  const { data } = await http.post<PostDetail>('/author/posts', payload)
  return data
}

export async function updateAuthorPost(id: number, payload: UpdatePostPayload): Promise<PostDetail> {
  const { data } = await http.put<PostDetail>(`/author/posts/${id}`, payload)
  return data
}

export async function submitForReview(id: number): Promise<void> {
  await http.put(`/author/posts/${id}/submit`)
}

export async function deleteAuthorPost(id: number): Promise<void> {
  await http.delete(`/author/posts/${id}`)
}

export async function getAuthorStats(): Promise<AuthorStatsDTO> {
  const { data } = await http.get<AuthorStatsDTO>('/author/stats')
  return data
}

export async function getAuthorProfile(): Promise<AuthorDTO> {
  const { data } = await http.get<AuthorDTO>('/author/profile')
  return data
}

export async function updateAuthorProfile(payload: UpdateProfilePayload): Promise<AuthorDTO> {
  const { data } = await http.put<AuthorDTO>('/author/profile', payload)
  return data
}

export async function changePassword(payload: ChangePasswordPayload): Promise<void> {
  await http.put('/author/password', payload)
}

export async function getAdminPosts(status?: string): Promise<PostSummary[]> {
  const params: Record<string, unknown> = {}
  if (status) params.status = status
  const { data } = await http.get<PostSummary[]>('/admin/posts', { params })
  return data
}

export async function unpublishPost(id: number): Promise<void> {
  await http.put(`/admin/posts/${id}/unpublish`)
}

export async function cancelSchedule(id: number): Promise<void> {
  await http.put(`/author/posts/${id}/cancel-schedule`)
}

export async function updateSchedule(id: number, scheduledAt: string, timezone?: string): Promise<void> {
  await http.put(`/author/posts/${id}/schedule`, null, { params: { scheduledAt, timezone: timezone || 'Asia/Shanghai' } })
}

export async function getRevisionDiff(id: number): Promise<RevisionDiffDTO> {
  const { data } = await http.get<RevisionDiffDTO>(`/author/posts/${id}/revision-diff`)
  return data
}

export async function getRevisionDetail(parentPostId: number): Promise<PostDetail> {
  const { data } = await http.get<PostDetail>(`/author/posts/${parentPostId}/revision`)
  return data
}

export async function discardRevision(id: number): Promise<void> {
  await http.delete(`/author/posts/${id}/revision`)
}

export async function getScheduledTasks(page = 1, size = 20): Promise<PageResponse<ScheduledTaskDTO>> {
  const { data } = await http.get<PageResponse<ScheduledTaskDTO>>('/admin/posts/scheduled', { params: { page, size } })
  return data
}

export async function forcePublishScheduled(id: number): Promise<void> {
  await http.put(`/admin/posts/${id}/force-publish`)
}

export async function adminCancelSchedule(id: number): Promise<void> {
  await http.put(`/admin/posts/${id}/cancel-schedule`)
}

export async function getRevisionDiffAdmin(id: number): Promise<RevisionDiffDTO> {
  const { data } = await http.get<RevisionDiffDTO>(`/admin/reviews/${id}/revision-diff`)
  return data
}

export async function createPreview(postId: number): Promise<PostPreviewDTO> {
  const { data } = await http.post<PostPreviewDTO>(`/author/schedule/preview/${postId}`)
  return data
}

export async function createBatchSchedule(payload: BatchScheduleRequest): Promise<BatchScheduleDTO> {
  const { data } = await http.post<BatchScheduleDTO>('/author/schedule/batch', payload)
  return data
}

export async function listBatchSchedules(): Promise<BatchScheduleDTO[]> {
  const { data } = await http.get<BatchScheduleDTO[]>('/author/schedule/batch')
  return data
}

export async function cancelBatchSchedule(batchId: number): Promise<void> {
  await http.delete(`/author/schedule/batch/${batchId}`)
}

export async function updateScheduleWithTimezone(id: number, payload: UpdateScheduleRequest): Promise<void> {
  await http.put(`/author/schedule/posts/${id}`, payload)
}

export async function getScheduleCalendar(year: number, month: number): Promise<ScheduleCalendarDTO> {
  const { data } = await http.get<ScheduleCalendarDTO>('/author/schedule/calendar', { params: { year, month } })
  return data
}

export async function getScheduleStats(start?: string, end?: string): Promise<ScheduleStatsDTO> {
  const params: Record<string, unknown> = {}
  if (start) params.start = start
  if (end) params.end = end
  const { data } = await http.get<ScheduleStatsDTO>('/author/schedule/stats', { params })
  return data
}

export async function getTaskLogs(postId: number, page = 1, size = 20): Promise<PageResponse<ScheduledTaskLogDTO>> {
  const { data } = await http.get<PageResponse<ScheduledTaskLogDTO>>(`/author/schedule/logs/${postId}`, { params: { page, size } })
  return data
}
