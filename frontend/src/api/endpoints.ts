import { http } from './client';
import type {
  AnalyticsSummary,
  AuthResponse,
  CategoryPerformance,
  ContentIdea,
  ContentIdeaInput,
  FollowerSnapshot,
  FormatSummary,
  GroupPerformance,
  IdeaStatus,
  Livestream,
  LivestreamInput,
  PageResponse,
  StreamReview,
  StreamReviewInput,
  StreamViewersPoint,
  TikTokStatus,
  TikTokSyncResult,
  TimeSeriesPoint,
  UserProfile,
  Video,
  VideoInput,
  VideosVsStreams,
} from './types';

const V1 = '/api/v1';

function query(params: Record<string, string | number | undefined | null>): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') search.set(key, String(value));
  }
  const qs = search.toString();
  return qs ? `?${qs}` : '';
}

export const authApi = {
  register: (body: { email: string; password: string; displayName: string; timeZone?: string }) =>
    http.post<AuthResponse>(`${V1}/auth/register`, body),
  login: (body: { email: string; password: string }) =>
    http.post<AuthResponse>(`${V1}/auth/login`, body),
  logout: (refreshToken: string) => http.post<void>(`${V1}/auth/logout`, { refreshToken }),
};

export const userApi = {
  me: () => http.get<UserProfile>(`${V1}/users/me`),
  updateProfile: (body: { displayName: string; defaultPlatform: string; timeZone: string }) =>
    http.put<UserProfile>(`${V1}/users/me`, body),
};

export interface ListParams {
  q?: string;
  platform?: string;
  category?: string;
  contentCategory?: string;
  game?: string;
  dateFrom?: string;
  dateTo?: string;
  page?: number;
  size?: number;
  sort?: string;
  direction?: string;
}

export const livestreamApi = {
  list: (params: ListParams) => http.get<PageResponse<Livestream>>(`${V1}/livestreams${query({ ...params })}`),
  get: (id: string) => http.get<Livestream>(`${V1}/livestreams/${id}`),
  create: (body: LivestreamInput) => http.post<Livestream>(`${V1}/livestreams`, body),
  update: (id: string, body: LivestreamInput) => http.put<Livestream>(`${V1}/livestreams/${id}`, body),
  remove: (id: string) => http.delete<void>(`${V1}/livestreams/${id}`),
};

export const reviewApi = {
  get: (livestreamId: string) => http.get<StreamReview>(`${V1}/livestreams/${livestreamId}/review`),
  upsert: (livestreamId: string, body: StreamReviewInput) =>
    http.put<StreamReview>(`${V1}/livestreams/${livestreamId}/review`, body),
  remove: (livestreamId: string) => http.delete<void>(`${V1}/livestreams/${livestreamId}/review`),
};

export const videoApi = {
  list: (params: ListParams) => http.get<PageResponse<Video>>(`${V1}/videos${query({ ...params })}`),
  get: (id: string) => http.get<Video>(`${V1}/videos/${id}`),
  create: (body: VideoInput) => http.post<Video>(`${V1}/videos`, body),
  update: (id: string, body: VideoInput) => http.put<Video>(`${V1}/videos/${id}`, body),
  remove: (id: string) => http.delete<void>(`${V1}/videos/${id}`),
};

export const ideaApi = {
  list: () => http.get<ContentIdea[]>(`${V1}/ideas`),
  create: (body: ContentIdeaInput) => http.post<ContentIdea>(`${V1}/ideas`, body),
  update: (id: string, body: ContentIdeaInput) => http.put<ContentIdea>(`${V1}/ideas/${id}`, body),
  updateStatus: (id: string, status: IdeaStatus) =>
    http.patch<ContentIdea>(`${V1}/ideas/${id}/status`, { status }),
  remove: (id: string) => http.delete<void>(`${V1}/ideas/${id}`),
};

export const followerApi = {
  list: () => http.get<FollowerSnapshot[]>(`${V1}/followers`),
  record: (body: { snapshotDate: string; followerCount: number }) =>
    http.post<FollowerSnapshot>(`${V1}/followers`, body),
  remove: (id: string) => http.delete<void>(`${V1}/followers/${id}`),
};

export const analyticsApi = {
  summary: (from: string, to: string) =>
    http.get<AnalyticsSummary>(`${V1}/analytics/summary${query({ from, to })}`),
  followers: (from: string, to: string) =>
    http.get<TimeSeriesPoint[]>(`${V1}/analytics/followers${query({ from, to })}`),
  views: (from: string, to: string) =>
    http.get<TimeSeriesPoint[]>(`${V1}/analytics/views${query({ from, to })}`),
  engagement: (from: string, to: string) =>
    http.get<TimeSeriesPoint[]>(`${V1}/analytics/engagement${query({ from, to })}`),
  streamViewers: (from: string, to: string) =>
    http.get<StreamViewersPoint[]>(`${V1}/analytics/stream-viewers${query({ from, to })}`),
  categories: (from: string, to: string) =>
    http.get<CategoryPerformance>(`${V1}/analytics/categories${query({ from, to })}`),
  dayOfWeek: (from: string, to: string) =>
    http.get<GroupPerformance[]>(`${V1}/analytics/day-of-week${query({ from, to })}`),
  postingTimes: (from: string, to: string) =>
    http.get<GroupPerformance[]>(`${V1}/analytics/posting-times${query({ from, to })}`),
  hashtags: (from: string, to: string) =>
    http.get<GroupPerformance[]>(`${V1}/analytics/hashtags${query({ from, to })}`),
  formats: (from: string, to: string) =>
    http.get<FormatSummary[]>(`${V1}/analytics/formats${query({ from, to })}`),
  videosVsStreams: (from: string, to: string) =>
    http.get<VideosVsStreams>(`${V1}/analytics/videos-vs-streams${query({ from, to })}`),
};

export const tiktokApi = {
  status: () => http.get<TikTokStatus>(`${V1}/tiktok/status`),
  connectUrl: () => http.get<{ authorizationUrl: string }>(`${V1}/tiktok/connect`),
  sync: () => http.post<TikTokSyncResult>(`${V1}/tiktok/sync`),
  disconnect: () => http.delete<void>(`${V1}/tiktok`),
};

export const dataApi = {
  seedDemo: () => http.post<void>(`${V1}/data/demo`),
  clearDemo: () => http.delete<void>(`${V1}/data/demo`),
  exportVideos: () => http.get<string>(`${V1}/data/export/videos`),
  exportLivestreams: () => http.get<string>(`${V1}/data/export/livestreams`),
};
