
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import $axios from '../api/controller';
import { Meeting } from '../types';
import { triggerBlobDownload } from '../utils/downloadFile';

interface UseRecordsLogicOptions {
  itemsPerPage?: number;
  page?: number;
  keyword?: string;
  categoryId?: number | null;
}

interface UseRecordsLogicResult {
  meetings: Meeting[];
  totalCount: number;
  currentPage: number;
  searchQuery: string;
  isLoading: boolean;
  isPlaceholderData: boolean;
  itemsPerPage: number;
  handleDelete: (id: string) => Promise<void>;
  handleDownloadAudio: (sessionId: string) => Promise<void>;
  isDeleting: boolean;
}

export function useRecordsLogic({
  itemsPerPage = 5,
  page = 1,
  keyword = '',
  categoryId = null,
}: UseRecordsLogicOptions = {}): UseRecordsLogicResult {
  const queryClient = useQueryClient();
  const currentPage = Math.max(1, page);
  const searchQuery = keyword.trim();

  // Fetch meetings with pagination and search
  // Mapping currentPage (1-indexed) to API page (0-indexed)
  const { data, isLoading, isPlaceholderData } = useQuery({
    ...$axios.meetings.getMeetings({
      keyword: searchQuery,
      page: currentPage - 1,
      size: itemsPerPage,
      categoryId,
    }),
    placeholderData: (previousData) => previousData,
  });
  const meetings = data?.meetings || [];
  const totalCount = data?.totalCount || 0;

  // Delete Mutation
  const deleteMutation = useMutation({
    mutationFn: (id: string) => $axios.meetings.deleteMeeting(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['meetings'] });
    },
  });

  const handleDelete = async (id: string): Promise<void> => {
    await deleteMutation.mutateAsync(id);
  };

  const handleDownloadAudio = async (sessionId: string): Promise<void> => {
    if (!sessionId) {
      alert('녹음 파일을 찾을 수 없습니다.');
      return;
    }

    try {
      const { blob, filename } = await $axios.meetings.downloadSessionAudio(sessionId);
      triggerBlobDownload(blob, filename ?? `recording-${sessionId}.webm`);
    } catch (error) {
      console.error('Failed to download session audio:', error);
      const responseStatus =
        typeof error === 'object' && error !== null && 'response' in error
          ? (error as { response?: { status?: number } }).response?.status
          : undefined;

      if (responseStatus === 403) {
        alert('같은 회사의 회의 녹음만 다운로드할 수 있습니다.');
        return;
      }

      alert('녹음 파일 다운로드 중 오류가 발생했습니다.');
    }
  };

  return {
    meetings,
    totalCount,
    currentPage,
    searchQuery,
    isLoading,
    isPlaceholderData,
    itemsPerPage,
    handleDelete,
    handleDownloadAudio,
    isDeleting: deleteMutation.isPending,
  };
}
