import axiosInstance from '../axiosInstance';
import { STTResponse } from '../../types';

interface RestResponse<TBody> {
  errorCode: string | null;
  errorMessage: string | null;
  body: TBody | null;
}

export interface ExternalSttGrantIssueResponse {
  externalSttToken: string;
  expiresAt: string;
  renewAfter: string;
}

/**
 * STT 관련 API 모듈
 */
export const sttApi = {
  /**
   * 실시간 STT WebSocket 연결용 짧은 grant를 발급받습니다.
   * POST /stt/external-grants/realtime
   */
  issueRealtimeGrant: async (sessionId: number): Promise<ExternalSttGrantIssueResponse> => {
    const response = await axiosInstance.post<RestResponse<ExternalSttGrantIssueResponse>>(
      '/stt/external-grants/realtime',
      { sessionId },
    );

    if (!response.data.body) {
      throw new Error('실시간 STT 연결 권한 응답이 비어 있습니다.');
    }

    return response.data.body;
  },

  /**
   * 특정 세션에 대한 STT 변환을 요청합니다.
   * POST /stt/sessions/{sessionId}/convert
   */
  convertSTT: async (sessionId: number): Promise<STTResponse | null> => {
    const response = await axiosInstance.post<STTResponse>(
      `/stt/sessions/${sessionId}/convert`,
      {}
    );
    // 204 No Content인 경우 null 반환 (비동기 처리 시작)
    return response.status === 204 ? null : response.data;
  },

  /**
   * STT 변환 상태를 확인하고 결과를 조회합니다.
   * GET /stt/sessions/{sessionId}
   */
  getSTTStatus: async (sessionId: number): Promise<STTResponse> => {
    try {
      const response = await axiosInstance.get<STTResponse>(`/stt/sessions/${sessionId}`);
      return response.data;
    } catch (error: any) {
      if (error.response?.status === 404) {
        // 404 means processing is still in progress or no result yet
        return {
          body: {
            fullText: '',
            segments: []
          },
          speakers: [],
          language: '',
          duration: 0,
          errorCode: null,
          errorMessage: null
        };
      }
      throw error;
    }
  }
};

export default sttApi;
