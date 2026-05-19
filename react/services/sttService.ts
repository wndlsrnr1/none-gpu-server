
import { TranscriptSegment, STTResponse } from "../types";
import { audioApi } from "../api/modules/audio";
import { sttApi } from "../api/modules/stt";
import { currentAIConfig } from "../config/environment";
import { readAccessToken } from "../auth/tokenStorage";

/** WhisperLiveKit: 첫 메시지. useAudioWorklet에 따라 PCM vs WebM 전송 결정. */
export interface WLKConfigMessage {
  type: "config";
  useAudioWorklet: boolean;
}

/** WhisperLiveKit: response.to_dict() 스트림. lines=확정 라인, buffer_transcription=임시. */
export interface WLKStreamLine {
  speaker: number;
  text: string;
  start: string;
  end: string;
  translation?: string;
  detected_language?: string;
}

export interface WLKStreamMessage {
  status?: string;
  lines?: WLKStreamLine[];
  buffer_transcription?: string;
  buffer_diarization?: string;
  buffer_translation?: string;
  remaining_time_transcription?: number;
  remaining_time_diarization?: number;
  error?: string;
}

/** 서버 → 클라이언트 메시지 (config | 스트림 | ready_to_stop | error). */
export type SttMessage =
  | WLKConfigMessage
  | (WLKStreamMessage & { type?: string })
  | { type: "ready_to_stop" }
  | { type: "error"; message?: string };

type AudioLevelListener = (level: number) => void;

interface SttConnectOptions {
  backupWsUrl?: string;
  sessionId?: number;
  externalSttToken: string;
  onAudioLevel?: AudioLevelListener;
}

interface SttReconnectOptions {
  externalSttToken: string;
  onReconnect?: () => void;
}

export class SttService {
  private socket: WebSocket | null = null;
  private backupSocket: WebSocket | null = null;
  private audioContext: AudioContext | null = null;
  private processor: ScriptProcessorNode | null = null;
  private stream: MediaStream | null = null;
  private mediaRecorder: MediaRecorder | null = null;
  private recordedChunks: Blob[] = [];
  private sessionId: string | null = null;
  private useAudioWorklet: boolean = false;
  private headerChunk: Blob | null = null;
  private audioBufferRef: Blob[] = [];
  private isPlannedReset: boolean = false;
  private onReconnectCallback: (() => void) | null = null;
  private backupSocketUrl: string | null = null;
  private backupBufferRef: ArrayBuffer[] = [];
  private backupFinalizeResolver: (() => void) | null = null;
  private backupFinalizeRejector: ((reason?: unknown) => void) | null = null;
  private onAudioLevel: AudioLevelListener | null = null;
  /** config 수신 후 PCM 전송 시작까지 초기 지연(ms). 서버 준비·과도 전송 방지. */
  private static readonly INITIAL_SEND_DELAY_MS = 200;
  /** PCM 전송 간격을 늘리기 위한 버퍼 크기(샘플). 4096 ≈ 256ms @ 16kHz. */
  private static readonly AUDIO_BUFFER_SIZE = 4096;
  /** WebM 소켓 전송 주기(ms). 500 = 0.5초마다(초당 2회). */
  private static readonly WEBM_TIMESLICE_MS = 250;

  private readonly WS_ENDPOINT =
    (import.meta.env.VITE_STT_WS_URL as string | undefined) ||
    `${currentAIConfig.wsBaseUrl}${currentAIConfig.sttEndpoint}`;

  /**
   * Connects to the WhisperLiveKit-style STT WebSocket. Config 수신 후 오디오 전송 시작.
   * 스트림 메시지는 onStreamUpdate(payload)로 한 번에 전달 (lines=확정, buffer_*=임시).
   */
  async connect(
    onStreamUpdate: (payload: WLKStreamMessage) => void,
    onError: (error: string) => void,
    onClose: () => void,
    options: SttConnectOptions
  ): Promise<void> {
    try {
      const realtimeSocketUrl = this.buildRealtimeWsUrl(options.externalSttToken);
      this.stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      this.sessionId = options?.sessionId ? String(options.sessionId) : null;
      this.backupSocketUrl = options?.backupWsUrl ? this.buildBackupWsUrl(options.backupWsUrl) : null;
      this.onAudioLevel = options?.onAudioLevel ?? null;

      if (this.backupSocketUrl) {
        this.connectBackupSocket(onError);
      }

      this.socket = new WebSocket(realtimeSocketUrl);

      this.socket.onopen = () => {
        console.log("✅ STT WebSocket connected (waiting for config)");
        // 오디오 전송은 config 수신 후 onmessage에서 setupAudioProcessing() 호출
      };

      this.socket.onmessage = (event) => {
        try {
          const data = JSON.parse(event.data) as SttMessage & { type?: string; text?: string; is_final?: boolean; message?: string };

          if (data.type === "config") {
            const config = data as WLKConfigMessage;
            this.useAudioWorklet = !!config.useAudioWorklet;
            console.log("📋 STT config: useAudioWorklet =", this.useAudioWorklet);
            this.setupAudioProcessing();
            if (this.useAudioWorklet) {
              this.startMediaRecorder();
            } else {
              this.startMediaRecorderForWebSocket();
            }
            return;
          }

          if (data.type === "ready_to_stop") {
            console.log("ℹ️ STT ready_to_stop received");
            return;
          }

          if (data.type === "error") {
            const err = data as { type: "error"; message?: string };
            console.error("❌ STT Server Error:", err.message);
            onError(err.message ?? "서버 오류가 발생했습니다.");
            return;
          }

          // 레거시: type "transcription", text, is_final → WLKStreamMessage 형태로 변환
          const withText = data as { type?: string; text?: string; is_final?: boolean };
          if (withText.type === "transcription" && withText.text !== undefined) {
            const legacy: WLKStreamMessage = withText.is_final
              ? { lines: [{ speaker: 1, text: withText.text, start: "0:00:00", end: "0:00:00" }] }
              : { buffer_transcription: withText.text };
            onStreamUpdate(legacy);
            return;
          }

          // 스트림 메시지 (WhisperLiveKit response.to_dict()) — 그대로 한 번에 전달
          const stream = data as WLKStreamMessage;
          onStreamUpdate(stream);
        } catch (e) {
          console.error("❌ Failed to parse STT message:", e);
        }
      };

      this.socket.onerror = () => {
        console.error("❌ STT WebSocket error.");
        onError("서버 연결에 실패했습니다.");
      };

      this.socket.onclose = () => {
        console.log("ℹ️ STT WebSocket closed");
        if (!this.isPlannedReset) {
          this.cleanup();
          onClose();
        }
      };

    } catch (e) {
      console.error("❌ Failed to start STT session:", e);
      onError("마이크 권한을 확인해주세요.");
      throw e;
    }
  }

  /** useAudioWorklet === true: 파일 저장용만. 소켓에는 PCM 전송. */
  private startMediaRecorder() {
    if (!this.stream) return;

    this.recordedChunks = [];
    const options = { mimeType: 'audio/webm;codecs=opus' };

    if (!MediaRecorder.isTypeSupported(options.mimeType)) {
      console.warn('webm/opus not supported, using default');
      this.mediaRecorder = new MediaRecorder(this.stream);
    } else {
      this.mediaRecorder = new MediaRecorder(this.stream, options);
    }

    this.mediaRecorder.ondataavailable = (event) => {
      if (event.data && event.data.size > 0) {
        if (!this.headerChunk && this.recordedChunks.length === 0) {
          this.headerChunk = event.data;
        }
        this.recordedChunks.push(event.data);
      }
    };

    this.mediaRecorder.start(1000);
    console.log("✅ MediaRecorder started (file only)");
  }

  /** useAudioWorklet === false: WebM을 소켓 + 파일로. 예제와 동일. */
  private startMediaRecorderForWebSocket() {
    if (!this.stream || !this.socket) return;

    this.recordedChunks = [];
    const mimeType = 'audio/webm';
    const options = MediaRecorder.isTypeSupported(mimeType)
      ? { mimeType }
      : undefined;

    this.mediaRecorder = options
      ? new MediaRecorder(this.stream, options)
      : new MediaRecorder(this.stream);

    this.mediaRecorder.ondataavailable = (event) => {
      if (event.data && event.data.size > 0) {
        if (!this.headerChunk) {
          this.headerChunk = event.data;
        }
        this.recordedChunks.push(event.data);
        if (this.socket?.readyState === WebSocket.OPEN) {
          this.socket.send(event.data);
        } else {
          this.audioBufferRef.push(event.data);
        }
      }
    };

    this.mediaRecorder.start(SttService.WEBM_TIMESLICE_MS);
    console.log("✅ MediaRecorder started (WebM to socket + file)");
  }

  private setupAudioProcessing() {
    if (!this.stream || !this.socket || this.audioContext || this.processor) return;

    this.audioContext = new (window.AudioContext || (window as any).webkitAudioContext)({ sampleRate: 16000 });
    const source = this.audioContext.createMediaStreamSource(this.stream);
    const bufferSize = SttService.AUDIO_BUFFER_SIZE;
    this.processor = this.audioContext.createScriptProcessor(bufferSize, 1, 1);

    const startSendAt = Date.now() + SttService.INITIAL_SEND_DELAY_MS;

    this.processor.onaudioprocess = (event) => {
      const float32 = event.inputBuffer.getChannelData(0);
      this.emitAudioLevel(float32);
      const int16 = this.float32ToInt16(float32);
      const pcmBuffer = int16.buffer.slice(0);

      if (this.backupSocket) {
        if (this.backupSocket.readyState === WebSocket.OPEN) {
          this.backupSocket.send(pcmBuffer);
        } else if (this.backupSocket.readyState === WebSocket.CONNECTING) {
          this.backupBufferRef.push(pcmBuffer);
        }
      }

      if (this.socket?.readyState !== WebSocket.OPEN) return;
      if (Date.now() < startSendAt) return;
      if (this.useAudioWorklet) {
        this.socket.send(pcmBuffer);
      }
    };

    source.connect(this.processor);
    this.processor.connect(this.audioContext.destination);
  }

  private float32ToInt16(float32: Float32Array): Int16Array {
    const l = float32.length;
    const int16 = new Int16Array(l);
    const limit = 32767;

    for (let i = 0; i < l; i++) {
      const source = float32[i] ?? 0;
      const scaled = source * limit;
      const clamped = Math.max(-limit - 1, Math.min(limit, scaled));
      int16[i] = clamped;
    }
    return int16;
  }

  private emitAudioLevel(float32: Float32Array): void {
    if (!this.onAudioLevel || float32.length === 0) {
      return;
    }

    let sum = 0;
    for (let i = 0; i < float32.length; i++) {
      const sample = float32[i] ?? 0;
      sum += sample * sample;
    }

    const rms = Math.sqrt(sum / float32.length);
    const normalized = Math.min(1, rms / 0.08);
    this.onAudioLevel(normalized);
  }

  /**
   * Stops session and returns the recorded audio Blob.
   */
  async stopSession(): Promise<Blob | null> {
    return new Promise((resolve) => {
      if (!this.mediaRecorder || this.mediaRecorder.state === 'inactive') {
        this.disconnect();
        resolve(null);
        return;
      }

      this.mediaRecorder.onstop = () => {
        const blob = new Blob(this.recordedChunks, { type: this.mediaRecorder?.mimeType || 'audio/webm' });
        console.log("✅ Recording stopped, Blob size:", blob.size);
        this.finalizeBackupSocket()
          .catch((error) => {
            console.error('❌ Failed to finalize recording backup socket', error);
          })
          .finally(() => {
            this.disconnect();
            resolve(blob);
          });
      };

      if (!this.useAudioWorklet && this.socket?.readyState === WebSocket.OPEN) {
        const emptyBlob = new Blob([], { type: 'audio/webm' });
        this.socket.send(emptyBlob);
      }
      this.mediaRecorder.stop();
    });
  }

  /**
   * Disconnects and cleans up resources.
   */
  disconnect() {
    if (this.socket) {
      if (this.socket.readyState === WebSocket.OPEN) {
        this.socket.close();
      }
      this.socket = null;
    }
    if (this.backupSocket) {
      if (this.backupSocket.readyState === WebSocket.OPEN) {
        this.backupSocket.close();
      }
      this.backupSocket = null;
    }
    this.hardCleanup();
  }

  private cleanup() {
    if (this.mediaRecorder && this.mediaRecorder.state !== 'inactive') {
      this.mediaRecorder.stop();
    }
    this.mediaRecorder = null;

    if (this.processor) {
      this.processor.disconnect();
      this.processor.onaudioprocess = null;
      this.processor = null;
    }

    if (this.audioContext) {
      if (this.audioContext.state !== 'closed') {
        this.audioContext.close();
      }
      this.audioContext = null;
    }

    if (this.stream) {
      this.stream.getTracks().forEach(track => track.stop());
      this.stream = null;
    }

    this.sessionId = null;
    this.backupSocketUrl = null;
    this.backupFinalizeResolver = null;
    this.backupFinalizeRejector = null;
    this.onAudioLevel = null;
  }

  private hardCleanup() {
    this.cleanup();
    this.recordedChunks = [];
    this.headerChunk = null;
    this.audioBufferRef = [];
    this.backupBufferRef = [];
  }

  async reconnect(
    onStreamUpdate: (payload: WLKStreamMessage) => void,
    onError: (error: string) => void,
    onClose: () => void,
    options: SttReconnectOptions
  ): Promise<void> {
    if (this.socket) {
      this.isPlannedReset = true;
      this.socket.close();
      this.socket = null;
    }

    this.onReconnectCallback = options.onReconnect || null;
    this.socket = new WebSocket(this.buildRealtimeWsUrl(options.externalSttToken));

    this.socket.onopen = () => {
      console.log("✅ STT WebSocket reconnected");

      if (this.headerChunk && this.socket?.readyState === WebSocket.OPEN) {
        this.socket.send(this.headerChunk);
      }

      while (this.audioBufferRef.length > 0 && this.socket?.readyState === WebSocket.OPEN) {
        const chunk = this.audioBufferRef.shift();
        if (chunk) {
          this.socket.send(chunk);
        }
      }

      if (this.onReconnectCallback) {
        this.onReconnectCallback();
      }

      this.isPlannedReset = false;
    };

    this.socket.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data) as SttMessage & { type?: string; text?: string; is_final?: boolean; message?: string };

        if (data.type === "config") {
          const config = data as WLKConfigMessage;
          this.useAudioWorklet = !!config.useAudioWorklet;
          console.log("📋 STT config (reconnect): useAudioWorklet =", this.useAudioWorklet);
          return;
        }

        if (data.type === "ready_to_stop") {
          console.log("ℹ️ STT ready_to_stop received");
          return;
        }

        if (data.type === "error") {
          const err = data as { type: "error"; message?: string };
          console.error("❌ STT Server Error:", err.message);
          onError(err.message ?? "서버 오류가 발생했습니다.");
          return;
        }

        const withText = data as { type?: string; text?: string; is_final?: boolean };
        if (withText.type === "transcription" && withText.text !== undefined) {
          const legacy: WLKStreamMessage = withText.is_final
            ? { lines: [{ speaker: 1, text: withText.text, start: "0:00:00", end: "0:00:00" }] }
            : { buffer_transcription: withText.text };
          onStreamUpdate(legacy);
          return;
        }

        const stream = data as WLKStreamMessage;
        onStreamUpdate(stream);
      } catch (e) {
        console.error("❌ Failed to parse STT message:", e);
      }
    };

    this.socket.onerror = () => {
      console.error("❌ STT WebSocket error on reconnect.");
      onError("서버 연결에 실패했습니다.");
    };

    this.socket.onclose = () => {
      console.log("ℹ️ STT WebSocket closed (reconnect)");
      if (!this.isPlannedReset) {
        this.cleanup();
        onClose();
      }
    };
  }

  getStreamingId() {
    return this.sessionId;
  }

  private connectBackupSocket(onError: (error: string) => void) {
    if (!this.backupSocketUrl) {
      return;
    }

    this.backupSocket = new WebSocket(this.backupSocketUrl);
    this.backupSocket.onopen = () => {
      console.log("✅ Recording backup WebSocket connected");
      while (this.backupBufferRef.length > 0 && this.backupSocket?.readyState === WebSocket.OPEN) {
        const chunk = this.backupBufferRef.shift();
        if (chunk) {
          this.backupSocket.send(chunk);
        }
      }
    };
    this.backupSocket.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data as string) as { type?: string; message?: string };
        if (data.type === 'error') {
          if (this.backupFinalizeRejector) {
            this.backupFinalizeRejector(new Error(data.message || '녹음 백업 저장에 실패했습니다.'));
            this.backupFinalizeResolver = null;
            this.backupFinalizeRejector = null;
          }
          onError(data.message || '녹음 백업 저장에 실패했습니다.');
          return;
        }
        if (data.type === 'finalized') {
          if (this.backupFinalizeResolver) {
            this.backupFinalizeResolver();
            this.backupFinalizeResolver = null;
            this.backupFinalizeRejector = null;
          }
        }
      } catch (error) {
        console.warn('Failed to parse recording backup message', error);
      }
    };
    this.backupSocket.onerror = () => {
      console.error("❌ Recording backup WebSocket error.");
      if (this.backupFinalizeRejector) {
        this.backupFinalizeRejector(new Error('녹음 백업 연결에 실패했습니다.'));
        this.backupFinalizeResolver = null;
        this.backupFinalizeRejector = null;
      }
      onError('녹음 백업 연결에 실패했습니다.');
    };
    this.backupSocket.onclose = () => {
      if (this.backupFinalizeResolver) {
        this.backupFinalizeResolver();
        this.backupFinalizeResolver = null;
        this.backupFinalizeRejector = null;
      }
    };
  }

  private sendChunkToBackup(chunk: ArrayBuffer) {
    if (!this.backupSocket) {
      return;
    }

    if (this.backupSocket.readyState === WebSocket.OPEN) {
      this.backupSocket.send(chunk);
      return;
    }

    if (this.backupSocket.readyState === WebSocket.CONNECTING) {
      this.backupBufferRef.push(chunk);
    }
  }

  private async finalizeBackupSocket(): Promise<void> {
    if (!this.backupSocket) {
      return;
    }

    if (this.backupSocket.readyState === WebSocket.CONNECTING) {
      await new Promise((resolve) => setTimeout(resolve, 200));
    }

    if (this.backupSocket.readyState !== WebSocket.OPEN) {
      return;
    }

    await new Promise<void>((resolve, reject) => {
      const timeoutId = window.setTimeout(() => {
        this.backupFinalizeResolver = null;
        this.backupFinalizeRejector = null;
        resolve();
      }, 1500);

      this.backupFinalizeResolver = () => {
        window.clearTimeout(timeoutId);
        resolve();
      };
      this.backupFinalizeRejector = (reason) => {
        window.clearTimeout(timeoutId);
        reject(reason);
      };

      this.backupSocket?.send('FINALIZE');
    });
  }

  private buildBackupWsUrl(relativePath: string): string {
    const accessToken = readAccessToken();
    if (!accessToken) {
      throw new Error('인증 토큰이 없어 녹음 백업 연결을 시작할 수 없습니다.');
    }

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const query = `accessToken=${encodeURIComponent(accessToken)}`;
    return `${protocol}//${window.location.host}${relativePath}?${query}`;
  }

  private buildRealtimeWsUrl(externalSttToken: string): string {
    if (!externalSttToken) {
      throw new Error('실시간 STT 연결 권한이 없어 연결을 시작할 수 없습니다.');
    }

    const url = new URL(this.WS_ENDPOINT, window.location.origin);
    if (url.protocol === 'http:') {
      url.protocol = 'ws:';
    }
    if (url.protocol === 'https:') {
      url.protocol = 'wss:';
    }
    url.searchParams.set('token', externalSttToken);
    return url.toString();
  }

  /**
   * Processes an audio file (Upload -> STT Convert -> Poll)
   */
  async processAudioFile(
    file: File,
    onProgress: (step: number) => void
  ): Promise<{ sessionId: number; transcript: TranscriptSegment[]; fullText: string }> {
    try {
      // Step 1: Upload (ProcessingStatus step 1)
      onProgress(1);
      const uploadRes = await audioApi.uploadAudioFile(file);
      const sessionId = uploadRes.body.session.id;

      // Step 2: Start STT (ProcessingStatus step 2)
      onProgress(2);
      await sttApi.convertSTT(sessionId);

      // Step 3: Wait for STT (ProcessingStatus step 3)
      onProgress(3);

      let attempts = 0;
      const MAX_ATTEMPTS = 120; // 10 minutes (5s * 120)

      while (attempts < MAX_ATTEMPTS) {
        const status = await sttApi.getSTTStatus(sessionId);

        // If we have fullText or segments, it's done
        if (status.body?.fullText || status.body?.segments?.length > 0) {
          const transcript: TranscriptSegment[] = status.body.segments.map(seg => ({
            speaker: 'Speaker', // Default speaker name, can be updated later by speaker diarization if available
            text: seg.text,
            timestamp: seg.start * 1000 // Convert to ms
          }));

          return {
            sessionId,
            transcript,
            fullText: status.body.fullText
          };
        }

        // Wait before next poll
        await new Promise(resolve => setTimeout(resolve, 5000));
        attempts++;
      }

      throw new Error("STT conversion timed out.");
    } catch (e) {
      console.error("❌ processAudioFile failed:", e);
      throw e;
    }
  }
}

export const sttService = new SttService();
