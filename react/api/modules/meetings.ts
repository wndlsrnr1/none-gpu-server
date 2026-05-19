
import axiosInstance from '../axiosInstance';
import { UseQueryOptions } from '@tanstack/react-query';
import {
  Meeting,
  MeetingStatus,
  LogoPosition,
  AsyncJobStatusResponse,
  AsyncUploadResponse,
  RecordingBootstrapResponse,
  RecoveryPrepareResponse,
  RecoverySessionItem,
} from '../../types';
import { getMediaUrl } from '../../utils/mediaUrl';
import { extractFilenameFromContentDisposition } from '../../utils/downloadFile';
import { normalizeDocumentSeparatorStyle, toDocumentSeparatorStyleValue } from '../../utils/documentSeparatorStyle';

const normalizeMeetingAt = (meetingAt?: string): string | undefined => {
  if (meetingAt === undefined) {
    return undefined;
  }
  if (meetingAt === '') {
    return '';
  }
  if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(meetingAt)) {
    return `${meetingAt}:00`;
  }
  return meetingAt;
};

export interface MeetingListResponse {
  errorCode: string | null;
  errorMessage: string | null;
  body: {
    meetings: Meeting[];
    totalCount: number;
  };
}

export interface MeetingListParams {
  keyword?: string;
  page?: number;
  size?: number;
  categoryId?: number | null;
  sort?: string;
}

interface RestResponse<TBody> {
  errorCode: string | null;
  errorMessage: string | null;
  body: TBody | null;
}

interface PageResponse<TItem> {
  count: number;
  next: string | null;
  previous: string | null;
  results: TItem[];
}

interface MinutesListItemResponse {
  id: number | string;
  sessionId: number | string;
  title: string;
  meetingAt: string;
  durationSec?: number | null;
  summary: string;
  templateName?: string;
  author?: string;
  departmentName?: string;
  createdAt?: string;
  updatedAt?: string;
  logoFileUrl?: string | null;
  logoPosition?: LogoPosition;
  logPosition?: LogoPosition;
  companyHeaderCenterText?: string | null;
  documentSeparatorStyle?: string | null;
  emailRecipients?: string[];
  documentSizeBytes?: number | null;
}

type MinutesListApiResponse = RestResponse<PageResponse<MinutesListItemResponse>>;

interface MinutesDetailResponse extends MinutesListItemResponse {
  templateId?: string | number;
  fullContent?: string;
  schedules?: Meeting['schedules'];
  meetingOverview?: string;
  meetingContent?: string;
  remarks?: string;
  sectionOrders?: string[];
  decisions?: string[];
  customFields?: Meeting['customFields'];
  createdById?: number;
}

type MinutesDetailApiResponse = RestResponse<MinutesDetailResponse>;

export type MinutesDocumentFormat = 'PDF' | 'DOCX' | 'HWP';

export interface MinutesDocumentDownloadResult {
  blob: Blob;
  filename?: string;
  contentType?: string;
}

export interface MinutesEmailSendResult {
  requestedRecipients: string[];
  sentRecipients: string[];
  failedRecipients: string[];
  requestedCount: number;
  sentCount: number;
  failedCount: number;
}

// Mock Data Generation
const generateMockMeetings = (): Meeting[] => {
  const titles = [
    "웨어러블 디바이스 설계 개선 및 배선 정리 회의",
    "뷰티 디바이스 소비자 경험 및 인식 조사 FGI",
    "웨어러블 에어백 조끼 설계 개선 및 배선 정리 회의",
    "스마트 안전 조끼 개선 및 배선 정리 회의",
    "뷰티 디바이스 사용자 심층 인터뷰 (FGD)",
    "3분기 마케팅 전략 기획 회의",
    "신규 모바일 앱 UX/UI 디자인 리뷰",
    "AI 기반 추천 알고리즘 고도화 회의",
    "클라우드 인프라 비용 절감 방안 논의",
    "하반기 채용 계획 및 인재상 수립"
  ];

  return Array.from({ length: 25 }).map((_, i) => ({
    id: (1000 + i).toString(),
    sessionId: `mock-session-${1000 + i}`,
    title: titles[i % titles.length],
    date: new Date(Date.now() - i * 86400000 * 2).toISOString(),
    durationSec: 3600,
    status: MeetingStatus.COMPLETED,
    transcript: [],
    summary: `## 회의 개요
웨어러블 디바이스의 하드웨어 결함(칩 파손, 방수) 해결, 복잡한 내부 배선 정리 방안, 그리고 가스 포켓 위치 및 무게 중심 분산 등 인체공학적 설계 수정에 대해 논의함.

## 주요 요약
주요 결정 사항으로 파손이 잦은 기존 칩을 내구성이 강한 방수 칩으로 교체하고, 난잡한 배선은 봉제 라인을 따라 정리하며 벨크로 커버를 활용해 마감하기로 합의했다. 또한 착용감 개선을 위해 가스 포켓 위치를 하향 조정하고, 무게 중심 균형을 위해 휴대폰 주머니를 반대편으로 이동하기로 결정했다.

## 결정 사항
- 칩 파손 및 방수 문제를 해결하기 위해 내구성이 강한 **방수 칩 시스템**으로 부품을 교체하기로 함.
- 배선 정리를 위해 **봉제 라인 가이드**를 신설하고 벨크로 마감을 적용함.
- 사용자 피드백을 반영하여 **가스 포켓** 위치를 5cm 하향 조정함.
`,
    schedules: [
      {
        id: 80,
        name: "방수 및 내구성 강화를 위한 부품(칩) 교체",
        speaker: "SPEAKER_00",
        assignee: "설계팀",
        dueAt: "2026-01-20",
        originText: "얘를 교체하면 되죠. 방수칩으로 이런 시스템으로 바꾸게 되면서"
      },
      {
        id: 81,
        name: "가스 포켓 위치 하향 조정",
        speaker: "SPEAKER_00",
        assignee: null,
        dueAt: null,
        originText: "위치만 바꾸면 돼요. 이런식으로."
      },
      {
        id: 82,
        name: "무게 균형을 위한 수납 주머니 위치 변경",
        speaker: "SPEAKER_00",
        assignee: "QA팀",
        dueAt: "2026-01-25",
        originText: "그래서 지금 있는 이 휴대폰 주머니, 얘를 반대로 보내버리잖아요."
      }
    ],
    participants: ["주인국", "SPEAKER_01(미상)", "SPEAKER_02(미상)"],
    templateId: i % 2 === 0 ? "general" : "brainstorm",
    templateName: i % 2 === 0 ? "일반 회의" : "아이디어 회의",
  }));
};

const MOCK_DATA = generateMockMeetings();

export function normalizeMinutesResponse(body: MinutesDetailResponse): Meeting {
  return {
    id: String(body.id),
    sessionId: String(body.sessionId),
    title: body.title,
    date: body.meetingAt,
    meetingAt: body.meetingAt,
    templateId: body.templateId,
    status: MeetingStatus.COMPLETED,
    transcript: [],
    summary: body.summary,
    fullContent: body.fullContent,
    schedules: body.schedules || [],
    participants: body.participants || [],
    templateName: body.templateName,
    departmentName: body.departmentName,
    author: body.author,
    meetingOverview: body.meetingOverview,
    meetingContent: body.meetingContent,
    remarks: body.remarks,
    sectionOrders: body.sectionOrders,
    decisions: body.decisions,
    customFields: body.customFields,
    logoFileUrl: getMediaUrl(body.logoFileUrl),
    logoPosition: body.logoPosition || body.logPosition,
    companyHeaderCenterText: body.companyHeaderCenterText || '',
    documentSeparatorStyle: normalizeDocumentSeparatorStyle(body.documentSeparatorStyle),
    emailRecipients: body.emailRecipients || [],
    createdById: body.createdById,
    createdAt: body.createdAt,
    updatedAt: body.updatedAt,
    durationSec: body.durationSec || 0,
    documentSizeBytes: body.documentSizeBytes ?? 0,
  };
}

const meetings = {
  getMeetings: ({
    keyword = '',
    page = 0,
    size = 20,
    categoryId = null,
    sort = 'createdAt,desc',
  }: MeetingListParams = {}): UseQueryOptions<MeetingListResponse['body'], Error, MeetingListResponse['body'], Array<string>> => ({
    queryKey: ['meetings', keyword, String(page), String(size), String(categoryId ?? ''), sort],
    queryFn: async () => {
      const response = await axiosInstance.get<MinutesListApiResponse>('/minutes', {
        params: {
          page,
          size,
          keyword: keyword || undefined,
          categoryId: categoryId ?? undefined,
          sort,
        }
      });
      
      const body = response.data.body;
      if (!body) return { meetings: [], totalCount: 0 };

      // Map legacy MinutesListItem to Meeting type
      const mappedMeetings: Meeting[] = body.results.map((m: MinutesListItemResponse) => ({
        id: String(m.id),
        sessionId: String(m.sessionId),
        title: m.title,
        date: m.meetingAt, // Legacy field name
        status: MeetingStatus.COMPLETED,
        durationSec: m.durationSec ?? 0,
        transcript: [],
        summary: m.summary,
        schedules: [],
        participants: [],
        templateName: m.templateName,
        author: m.author,
        departmentName: m.departmentName,
        createdAt: m.createdAt,
        updatedAt: m.updatedAt,
        logoFileUrl: getMediaUrl(m.logoFileUrl),
        logoPosition: m.logoPosition || m.logPosition,
        companyHeaderCenterText: m.companyHeaderCenterText || '',
        documentSeparatorStyle: normalizeDocumentSeparatorStyle(m.documentSeparatorStyle),
        emailRecipients: m.emailRecipients || [],
        documentSizeBytes: m.documentSizeBytes ?? 0,
      }));

      return {
        meetings: mappedMeetings,
        totalCount: body.count ?? mappedMeetings.length
      };
    },
  }),

  getMeeting: (id: string): UseQueryOptions<Meeting, Error, Meeting, string[]> => ({
    queryKey: ['meeting', id],
    queryFn: async () => {
      const response = await axiosInstance.get<MinutesDetailApiResponse>(`/minutes/${id}`);
      const b = response.data.body;
      if (!b) throw new Error('Meeting not found');

      return normalizeMinutesResponse(b);
    },
    enabled: !!id,
  }),

  updateMeeting: async (id: string, data: Partial<Meeting>): Promise<Meeting> => {
    // Filter and sanitize schedules to match legacy MinutesSchedule format
    const sanitizedSchedules = (data.schedules || [])
      .filter(s => s.name && s.name.trim() !== '') // Remove empty schedules
      .map(s => ({
        id: typeof s.id === 'string' ? parseInt(s.id, 10) || Date.now() : s.id,
        name: s.name,
        speaker: s.speaker || 'Unknown',
        assignee: s.assignee || '',
        dueAt: s.dueAt || '',
        originText: s.originText || '',
      }));

      // Map new Meeting type back to UpdateMinutesRequest
    const updateData = {
      title: data.title,
      summary: data.summary,
      fullContent: data.fullContent,
      participants: data.participants,
      schedules: sanitizedSchedules,
      meetingOverview: data.meetingOverview,
      meetingContent: data.meetingContent,
      remarks: data.remarks,
      sectionOrders: data.sectionOrders,
      decisions: data.decisions,
      customFields: data.customFields,
      departmentName: data.departmentName,
      logPosition: data.logoPosition,
      meetingAt: normalizeMeetingAt(data.meetingAt ?? data.date),
      author: data.author,
      companyHeaderCenterText: data.companyHeaderCenterText,
      documentSeparatorStyle: data.documentSeparatorStyle
        ? toDocumentSeparatorStyleValue(normalizeDocumentSeparatorStyle(data.documentSeparatorStyle))
        : undefined,
    };
    const response = await axiosInstance.patch<MinutesDetailApiResponse>(`/minutes/${id}`, updateData);
    const body = response.data.body;
    if (!body) throw new Error('Meeting update response is empty');
    return normalizeMinutesResponse(body);
  },

  updateMeetingWithLogo: async (id: string, data: Partial<Meeting>, logoFile?: File): Promise<Meeting> => {
    const updatedMeeting = await meetings.updateMeeting(id, data);

    if (logoFile) {
      return meetings.updateMeetingLogo(id, logoFile);
    }
    return updatedMeeting;
  },

  updateMeetingLogo: async (
    id: string,
    logoFile: File
  ): Promise<Meeting> => {
    const formData = new FormData();
    formData.append('logoFile', logoFile);

    const response = await axiosInstance.put<MinutesDetailApiResponse>(`/minutes/${id}/logo`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });

    const meeting = response.data.body;
    if (!meeting) throw new Error('Meeting logo update response is empty');
    return normalizeMinutesResponse(meeting);
  },

  deleteMeeting: async (id: string): Promise<void> => {
    await axiosInstance.delete(`/minutes/${id}`);
  },

  downloadMinutesDocument: async (
    id: string,
    format: MinutesDocumentFormat,
  ): Promise<MinutesDocumentDownloadResult> => {
    const response = await axiosInstance.get<Blob>(`/minutes/${id}/documents`, {
      params: { format },
      responseType: 'blob',
    });

    const contentDispositionHeader = response.headers['content-disposition'];
    const contentTypeHeader = response.headers['content-type'];

    return {
      blob: response.data,
      filename: extractFilenameFromContentDisposition(contentDispositionHeader),
      contentType: contentTypeHeader,
    };
  },

  downloadSessionAudio: async (
    sessionId: string | number,
  ): Promise<MinutesDocumentDownloadResult> => {
    const response = await axiosInstance.get<Blob>(`/sessions/${sessionId}/audio/download`, {
      responseType: 'blob',
    });

    const contentDispositionHeader = response.headers['content-disposition'];
    const contentTypeHeader = response.headers['content-type'];

    return {
      blob: response.data,
      filename: extractFilenameFromContentDisposition(contentDispositionHeader),
      contentType: contentTypeHeader,
    };
  },

  downloadMinutesTranscriptSource: async (
    id: string,
  ): Promise<MinutesDocumentDownloadResult> => {
    const response = await axiosInstance.get<Blob>(`/minutes/${id}/transcript-source`, {
      responseType: 'blob',
    });

    const contentDispositionHeader = response.headers['content-disposition'];
    const contentTypeHeader = response.headers['content-type'];

    return {
      blob: response.data,
      filename: extractFilenameFromContentDisposition(contentDispositionHeader),
      contentType: contentTypeHeader,
    };
  },

  sendMinutesDocumentsEmail: async (
    id: string,
    recipients: string[],
  ): Promise<MinutesEmailSendResult> => {
    const response = await axiosInstance.post(`/minutes/${id}/documents/email`, {
      recipients,
    });
    return response.data.body;
  },

  createMeeting: async (request: { sessionId: string; templateId: string; meetingStartTime: string; transcriptText?: string }): Promise<any> => {
    const response = await axiosInstance.post('/minutes', {
      sessionId: request.sessionId,
      templateId: Number(request.templateId),
      meetingStartTime: request.meetingStartTime,
      transcriptText: request.transcriptText
    });
    return response.data;
  }
};

export const meetingsMutations = {
  startAsyncUpload: async (params: {
    audio: File;
    templateId: string;
    meetingDateTime: string;
    sessionId?: number;
  }): Promise<AsyncUploadResponse> => {
    const formData = new FormData();
    formData.append('audio', params.audio);
    formData.append('templateId', params.templateId);
    formData.append('meetingDateTime', params.meetingDateTime);
    if (params.sessionId !== undefined) {
      formData.append('sessionId', String(params.sessionId));
    }

    const response = await axiosInstance.post<{
      errorCode: string | null;
      errorMessage: string | null;
      body: AsyncUploadResponse;
    }>('/minutes/async/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000,
    });

    if (response.data.errorCode) {
      throw new Error(response.data.errorMessage || 'Upload failed');
    }

    return response.data.body;
  },

  startRecordingSession: async (params: {
    sessionId?: number;
    recoveryMode?: boolean;
  }): Promise<RecordingBootstrapResponse> => {
    const response = await axiosInstance.post<{
      errorCode: string | null;
      errorMessage: string | null;
      body: RecordingBootstrapResponse;
    }>('/sessions/recording/start', params);

    if (response.data.errorCode) {
      throw new Error(response.data.errorMessage || 'Failed to start recording session');
    }

    return response.data.body;
  },

  getRecoverySessions: async (): Promise<RecoverySessionItem[]> => {
    const response = await axiosInstance.get<{
      errorCode: string | null;
      errorMessage: string | null;
      body: { sessions: RecoverySessionItem[] };
    }>('/sessions/recovery');

    if (response.data.errorCode) {
      throw new Error(response.data.errorMessage || 'Failed to load recovery sessions');
    }

    return response.data.body.sessions || [];
  },

  prepareRecoverySession: async (sessionId: number): Promise<RecoveryPrepareResponse> => {
    const response = await axiosInstance.post<{
      errorCode: string | null;
      errorMessage: string | null;
      body: RecoveryPrepareResponse;
    }>(`/sessions/${sessionId}/recovery/prepare`);

    if (response.data.errorCode) {
      throw new Error(response.data.errorMessage || 'Failed to prepare recovery session');
    }

    return response.data.body;
  },

  startRecoveryAsync: async (params: {
    sessionId: number;
    templateId: string;
    meetingDateTime: string;
  }): Promise<AsyncUploadResponse> => {
    const response = await axiosInstance.post<{
      errorCode: string | null;
      errorMessage: string | null;
      body: AsyncUploadResponse;
    }>(`/minutes/async/sessions/${params.sessionId}/recovery`, {
      templateId: Number(params.templateId),
      meetingDateTime: params.meetingDateTime,
    });

    if (response.data.errorCode) {
      throw new Error(response.data.errorMessage || 'Failed to start recovery processing');
    }

    return response.data.body;
  },

  getAsyncJobStatus: async (jobId: string): Promise<AsyncJobStatusResponse> => {
    const response = await axiosInstance.get<{
      errorCode: string | null;
      errorMessage: string | null;
      body: AsyncJobStatusResponse;
    }>(`/minutes/async/status/${jobId}`);

    if (response.data.errorCode) {
      throw new Error(response.data.errorMessage || 'Failed to get status');
    }

    return response.data.body;
  },
};

export default meetings;
