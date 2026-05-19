
export enum MeetingStatus {
  SCHEDULED = 'SCHEDULED', // 예약됨/대기
  RECORDING = 'RECORDING', // 녹음 중
  PROCESSING = 'PROCESSING', // 처리 중 (STT/요약)
  REVIEW = 'REVIEW', // 검토/미리보기
  COMPLETED = 'COMPLETED', // 완료됨
}

export interface TranscriptSegment {
  speaker: string;
  text: string;
  timestamp: number;
}

// 향후 일정 (Future Schedule) DDD Entity
export interface Schedule {
  id: number | string;
  name: string;
  speaker?: string;
  assignee?: string | null; // 담당자
  dueAt?: string | null;    // 마감일 (YYYY-MM-DD)
  originText?: string;      // 근거 발화
}

export interface Meeting {
  id: string; // minutesId
  sessionId: string; // UUID from WebSocket or backend
  title: string;
  date: string; // ISO string (meetingAt)
  meetingAt?: string; // Original field name for direct mapping
  durationSec: number;
  status: MeetingStatus;
  transcript: TranscriptSegment[];
  summary: string;
  fullContent?: string;
  schedules: Schedule[];
  participants: string[];
  templateId?: string | number;
  templateName?: string;
  departmentName?: string;
  author?: string;
  meetingOverview?: string;
  meetingContent?: string;
  remarks?: string;
  sectionOrders?: string[];
  decisions?: string[];
  customFields?: Record<string, any>;
  createdAt?: string;
  updatedAt?: string;
  logoFileUrl?: string;
  logoPosition?: LogoPosition;
  companyHeaderCenterText?: string;
  documentSeparatorStyle?: DocumentSeparatorStyle;
  emailRecipients?: string[];
  createdById?: number;
  documentSizeBytes?: number;
}

export interface STTSegment {
  id: number;
  start: number;
  end: number;
  text: string;
}

export interface STTSpeaker {
  speaker: string;
  start: number;
  end: number;
}

export interface STTResponse {
  errorCode: string | null;
  errorMessage: string | null;
  body: {
    fullText: string;
    segments: STTSegment[];
  };
  speakers: STTSpeaker[];
  language: string;
  duration: number;
}

export interface AudioUploadResponse {
  errorCode: string | null;
  errorMessage: string | null;
  body: {
    session: {
      id: number;
      companyId: number;
      createdById: number;
      departmentId: number | null;
      status: string;
      createdAt: string;
      updatedAt: string;
    };
    file: {
      id: number;
      filePath: string;
      sizeBytes: number;
      extension: string;
      durationSec: number | null;
      status: string;
      createdAt: string;
      updatedAt: string;
    };
  };
}

// 녹음 진행 중 임시 저장용
export interface DraftMeeting {
  startTime: number;
  transcript?: TranscriptSegment[];
  sessionId?: string;
  recoveryMode?: boolean;
  recoverySessionId?: number;
  templateId?: string | number;
  summary?: string;
  transcriptText?: string; // Plain text transcript from STT
  meetingOverview?: string;
  meetingContent?: string;
  remarks?: string;
  sectionOrders?: string[];
  decisions?: string[];
  participants?: string[];
  schedules?: Schedule[];
  audioFile?: File;
  isRecording?: boolean;
  asyncJobId?: string;
  result?: Meeting;
  logoPosition?: LogoPosition;
}

export interface RecordingBootstrapResponse {
  sessionId: number;
  backupWsUrl: string;
  recoveryMode: boolean;
}

export type RecoveryState = 'IN_PROGRESS' | 'RECOVERABLE';

export interface RecoverySessionItem {
  sessionId: number;
  recoveryState: RecoveryState;
  hasStreamSource: boolean;
  hasUploadedFile: boolean;
  hasMinutes: boolean;
  latestAsyncJobStatus: 'NONE' | 'PENDING' | 'RUNNING' | 'FAILED' | 'SUCCEEDED' | 'CANCELLED';
  recordingStartedAt?: string;
  durationSec?: number | null;
  canResume: boolean;
  canConvert: boolean;
  userMessage: string;
}

export interface RecoveryPrepareResponse {
  sessionId: number;
  preparedRecoveryFileId: number;
  sourceType: 'STREAM' | 'UPLOADED_COPIED';
}

export interface RecoveryNavigationState {
  sessionId: number;
  recoveryMode: boolean;
}

export type LogoPosition = 'top-left' | 'top-center' | 'top-right' | 'bottom-left' | 'bottom-center' | 'bottom-right';

export type DocumentSeparatorStyle =
  | 'solid'
  | 'dotted'
  | 'square-dotted'
  | 'short-dashed'
  | 'dashed'
  | 'long-dashed'
  | 'dash-dot'
  | 'dash-dot-dot';

export type TemplateFieldInstructionKey =
  | 'useMeetingOverview'
  | 'useMeetingContent'
  | 'useParticipants'
  | 'useTitle'
  | 'useSummary'
  | 'useDecisions'
  | 'useFutureSchedule'
  | 'useRemarks';

export interface TemplateSection {
  id: string;
  name: string;
  isEnabled: boolean;
  isDefault?: boolean; // 기본 제공 섹션 여부 (삭제 불가 등 제어용)
  instruction?: string;
}

export interface TemplateCategory {
  id: number;
  companyId: number;
  name: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface Template {
  id: string;
  name: string;
  description: string;
  prompt: string;
  icon: string;
  isDefault?: boolean;
  tags?: string[]; // 회의록 형식에 포함된 주요 항목들
  categoryId?: number | string | null;
  categoryName?: string | null;

  // New Fields for Advanced Template Management (Legacy compatibility)
  departmentName?: string;
  logoUrl?: string; // base64 or url
  logoPosition?: LogoPosition;
  companyHeaderCenterText?: string;
  documentSeparatorStyle?: DocumentSeparatorStyle;
  authorEmail?: string;
  recipients?: string[];
  sections?: TemplateSection[];
  allSections?: TemplateSection[];

  // Legacy specific boolean flags
  useMeetingOverview?: boolean;
  useMeetingContent?: boolean;
  useAuthor?: boolean;
  useParticipants?: boolean;
  useTitle?: boolean;
  useSummary?: boolean;
  useDecisions?: boolean;
  useFutureSchedule?: boolean;
  useRemarks?: boolean;
  useMeetingDate?: boolean;
  fieldsSchemaJsonString?: string;
  fieldInstructions?: Partial<Record<TemplateFieldInstructionKey, string>>;
  createdAt?: string;
}

// --- Auth Types ---
export interface User {
  id: string; // or number depending on backend, guide says User object
  email: string;
  name: string;
  profileImage?: string;
  phone?: string;
  role?: 'user' | 'admin';
  credit?: number;
  totalMinutes?: number;
  storageSubscription?: StorageSubscription;
}

export interface StorageSubscription {
  isActive: boolean;
  purchaseDate?: string;
  expiryDate?: string;
}

export interface CreditStat {
  label: string;
  value: string;
  icon: string;
}

export enum TransactionType {
  PURCHASE = 'PURCHASE',
  USAGE = 'USAGE',
  REFUND = 'REFUND',
  // Add other types as needed
}

export interface Transaction {
  id: number;
  amount: number;
  transactionType: TransactionType; // "PURCHASE" | "USAGE" ...
  resourceType: 'CREDIT' | 'STORAGE' | 'STORAGE_BYTE';
  price?: number;
  createdAt: string;
  description?: string; // Optional for mapped display
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
}

export interface FindIdRequest {
  email: string;
  phoneNumber: string;
}

export interface FindIdResponse {
  maskedEmail: string;
}

export interface UserProfileResponse {
  body: User; // Wrapper based on guide
}

export interface LoginRequest {
  email: string;
  password?: string;
}

export interface LoginOptions {
  rememberMe: boolean;
}

export interface SignupRequest {
  email: string;
  password: string;
  name: string;
  termsOfService: boolean;
  privacyPolicy: boolean;
  over14: boolean;
  marketingOptIn: boolean;
}

export type StorageMode = "local" | "session";

export interface VerifyResetPasswordRequest {
  email: string;
  code: string;
  newPassword: string;
}

export interface ResetPasswordConfirmRequest {
  token: string;
  newPassword: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface DeleteAccountRequest {
  currentPassword: string;
}
// --- Product & Payment Types ---
export type ResourceType = "CREDIT" | "STORAGE" | "STORAGE_BYTE";

export interface Product {
  id: number;
  name: string;
  amount: number;
  price: number;
  resourceType: ResourceType;
  createdAt: string;
  updatedAt: string;
}

export interface ProductsResponse {
  count: number;
  results: Product[];
}

export type OrderStatus = "PENDING" | "COMPLETED" | "CANCELLED";

export interface OrderItem {
  id: number;
  productId: number;
  productName: string;
  quantity: number;
  price: number;
}

export interface Order {
  id: number;
  totalPrice: number;
  orderItems: OrderItem[];
  status: OrderStatus;
  createdAt: string;
}

export interface CreateOrderRequest {
  orderItems: {
    productId: number;
    quantity: number;
  }[];
}

export type PaymentStatus = "PENDING" | "AWAITING_CALLBACK" | "SUCCESS" | "FAILED" | "CANCELLED";
export type PaymentMethod = "CARD" | "TRANSFER" | "VIRTUAL_ACCOUNT";

export interface Payment {
  id: number;
  orderId: number;
  amount: number;
  pgTransactionId: string;
  status: PaymentStatus;
  pgProvider: string;
  createdAt: string;
}

export interface CreatePaymentRequest {
  orderId: number;
  amount: number;
  paymentMethod: PaymentMethod;
}

export interface PaymentSuccessRequest {
  paymentKey: string;
  orderId: number;
}
// ------------------

// Mock Credit Data
export const CREDIT_PACKAGES = [
  { id: '1h', hours: 1, price: 5900, label: '1시간 패키지' },
  { id: '5h', hours: 5, price: 25000, label: '5시간 패키지' },
  { id: '10h', hours: 10, price: 45000, label: '10시간 패키지' },
];

// --- Async Meeting Processing Types ---
export type AsyncJobStatus = 'PENDING' | 'RUNNING' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED';
export type AsyncJobStage = 'STT_IN_PROGRESS' | 'MINUTES_IN_PROGRESS' | 'EMAIL_IN_PROGRESS' | 'COMPLETED' | 'FAILED';
export type AsyncEmailStatus = 'NOT_REQUESTED' | 'RUNNING' | 'SENT' | 'PARTIAL_FAILED' | 'FAILED' | 'SKIPPED';

/**
 * 비동기 회의록 상태 API의 프론트 응답 타입이다.
 *
 * Context:
 * - 호출자: GeneratingPage가 polling으로 받아 진행 단계와 실패 모달을 표시한다.
 * - 사용 목적: public API가 허용한 사용자 메시지, 오류 코드, 재시도 안내만 UI에 전달한다.
 * - 데이터 흐름: MinutesAsyncStatusResponse(JSON) -> AsyncJobStatusResponse -> GeneratingPage.
 *
 * Side effects:
 * - 타입 정의이므로 없음. 개발자 전용 provider 상세는 이 타입에 포함하지 않는다.
 */
export interface AsyncJobStatusResponse {
  jobId: string;
  status: AsyncJobStatus;
  sttStatus: AsyncJobStatus;
  minutesStatus: AsyncJobStatus;
  stage: AsyncJobStage;
  progressStep: 2 | 3 | 4 | 5;
  failedStage: 'STT' | 'MINUTES' | null;
  sessionId: string;
  minutesId?: string;
  result?: Meeting;
  errorMessage?: string;

  /**
   * 백엔드가 사용자 응답에 허용한 구조화 오류 코드다.
   * provider 원문 메시지나 quota JSON은 포함하지 않는다.
   */
  errorCode?: string;

  /**
   * provider가 제안한 재시도 대기 시간(초)이다.
   * UI는 양수일 때만 실패 메시지 뒤에 재시도 안내를 붙인다.
   */
  retryAfterSeconds?: number;
  emailStatus?: AsyncEmailStatus;
  emailRequestedCount?: number;
  emailSentCount?: number;
  emailFailedCount?: number;
  emailFailedRecipients?: string[];
  emailErrorMessage?: string;
}

export interface AsyncUploadResponse {
  jobId: string;
  sessionId: string;
}
