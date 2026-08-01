export type Platform = 'TIKTOK' | 'YOUTUBE' | 'TWITCH' | 'INSTAGRAM' | 'OTHER';
export const PLATFORMS: Platform[] = ['TIKTOK', 'YOUTUBE', 'TWITCH', 'INSTAGRAM', 'OTHER'];

export type IdeaStatus =
  | 'IDEA'
  | 'PLANNED'
  | 'RECORDING'
  | 'EDITING'
  | 'READY'
  | 'PUBLISHED'
  | 'ARCHIVED';
export const IDEA_STATUSES: IdeaStatus[] = [
  'IDEA',
  'PLANNED',
  'RECORDING',
  'EDITING',
  'READY',
  'PUBLISHED',
  'ARCHIVED',
];

export type IdeaPriority = 'LOW' | 'MEDIUM' | 'HIGH';

export interface UserProfile {
  id: string;
  email: string;
  displayName: string;
  defaultPlatform: Platform;
  timeZone: string;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: UserProfile;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
}

export interface Livestream {
  id: string;
  title: string;
  streamDate: string;
  startTime: string | null;
  endTime: string | null;
  durationMinutes: number | null;
  platform: Platform;
  category: string | null;
  averageViewers: number | null;
  peakViewers: number | null;
  newFollowers: number | null;
  likes: number | null;
  giftsRevenue: number | null;
  notes: string | null;
  tags: string[];
  demo: boolean;
  createdAt: string;
}

export interface LivestreamInput {
  title: string;
  streamDate: string;
  startTime: string | null;
  endTime: string | null;
  durationMinutes: number | null;
  platform: Platform;
  category: string | null;
  averageViewers: number | null;
  peakViewers: number | null;
  newFollowers: number | null;
  likes: number | null;
  giftsRevenue: number | null;
  notes: string | null;
  tags: string[];
}

export interface Video {
  id: string;
  title: string;
  platform: Platform;
  publishedAt: string;
  contentCategory: string | null;
  game: string | null;
  views: number | null;
  likes: number | null;
  comments: number | null;
  shares: number | null;
  saves: number | null;
  newFollowers: number | null;
  durationSeconds: number | null;
  videoUrl: string | null;
  caption: string | null;
  hashtags: string[];
  notes: string | null;
  engagementCount: number;
  engagementRate: number;
  viewToFollowerRate: number;
  demo: boolean;
  createdAt: string;
}

export interface VideoInput {
  title: string;
  platform: Platform;
  publishedAt: string;
  contentCategory: string | null;
  game: string | null;
  views: number | null;
  likes: number | null;
  comments: number | null;
  shares: number | null;
  saves: number | null;
  newFollowers: number | null;
  durationSeconds: number | null;
  videoUrl: string | null;
  caption: string | null;
  hashtags: string[];
  notes: string | null;
}

export interface ContentIdea {
  id: string;
  title: string;
  status: IdeaStatus;
  category: string | null;
  targetPlatform: Platform | null;
  priority: IdeaPriority;
  plannedPublishDate: string | null;
  notes: string | null;
  demo: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ContentIdeaInput {
  title: string;
  status: IdeaStatus;
  category: string | null;
  targetPlatform: Platform | null;
  priority: IdeaPriority;
  plannedPublishDate: string | null;
  notes: string | null;
}

export interface StreamReview {
  id: string;
  livestreamId: string;
  wentWell: string | null;
  wentPoorly: string | null;
  memorableMoments: string | null;
  clipTimestamps: string | null;
  technicalIssues: string | null;
  nextStreamIdeas: string | null;
  rating: number | null;
  updatedAt: string;
}

export interface StreamReviewInput {
  wentWell: string | null;
  wentPoorly: string | null;
  memorableMoments: string | null;
  clipTimestamps: string | null;
  technicalIssues: string | null;
  nextStreamIdeas: string | null;
  rating: number | null;
}

export interface FollowerSnapshot {
  id: string;
  snapshotDate: string;
  followerCount: number;
  demo: boolean;
}

export interface PeriodStats {
  totalVideoViews: number;
  totalVideosPosted: number;
  totalLivestreams: number;
  totalStreamingMinutes: number;
  averageLiveViewers: number;
  peakLiveViewers: number;
  averageEngagementRate: number;
  followerChange: number;
}

export interface AnalyticsSummary {
  totalFollowers: number | null;
  current: PeriodStats;
  previous: PeriodStats;
  bestVideo: { id: string; title: string; views: number; engagementRate: number } | null;
  bestLivestream: { id: string; title: string; peakViewers: number; streamDate: string } | null;
  recentActivity: { type: 'VIDEO' | 'LIVESTREAM'; id: string; title: string; date: string }[];
}

export interface TimeSeriesPoint {
  date: string;
  value: number;
}

export interface StreamViewersPoint {
  date: string;
  averageViewers: number;
  peakViewers: number;
}

export interface GroupPerformance {
  name: string;
  count: number;
  totalViews: number;
  averageViews: number;
  averageEngagementRate: number;
  lowSample: boolean;
}

export interface StreamGroupPerformance {
  name: string;
  count: number;
  averageViewers: number;
  peakViewers: number;
  totalMinutes: number;
  lowSample: boolean;
}

export interface CategoryPerformance {
  videosByCategory: GroupPerformance[];
  videosByGame: GroupPerformance[];
  streamsByCategory: StreamGroupPerformance[];
}

export interface FormatSummary {
  format: string;
  count: number;
  averageViews: number;
  averageEngagementRate: number;
  lowSample: boolean;
}

export interface VideosVsStreams {
  videoCount: number;
  videoViews: number;
  videoAverageEngagementRate: number;
  videoNewFollowers: number;
  streamCount: number;
  streamMinutes: number;
  streamAverageViewers: number;
  streamNewFollowers: number;
  lowSample: boolean;
}

export interface TikTokStatus {
  configured: boolean;
  connected: boolean;
  tiktokDisplayName: string | null;
  lastSyncAt: string | null;
}

export interface TikTokSyncResult {
  videosCreated: number;
  videosUpdated: number;
  followerCount: number | null;
}

export interface ApiErrorBody {
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: Record<string, string>;
}
