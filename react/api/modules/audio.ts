import axiosInstance from '../axiosInstance';
import { AudioUploadResponse } from '../../types';

/**
 * 오디오 파일을 서버에 업로드하고 세션을 생성하거나 기존 세션에 추가합니다.
 * POST /sessions/audio/upload
 */
export const audioApi = {
  uploadAudioFile: async (file: File, sessionId?: number): Promise<AudioUploadResponse> => {
    const formData = new FormData();
    formData.append("audio", file);

    if (sessionId !== undefined) {
      formData.append("sessionId", sessionId.toString());
    }

    const response = await axiosInstance.post<AudioUploadResponse>(
      "/sessions/audio/upload",
      formData
    );

    return response.data;
  }
};

export default audioApi;
