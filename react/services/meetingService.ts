
import meetingsApi, { MeetingListResponse } from '../api/modules/meetings';
import { Meeting, TranscriptSegment } from '../types';

export const meetingService = {
  /**
   * Fetch paginated list of meetings
   */
  getMeetings: async (query: string = '', page: number = 0, size: number = 20): Promise<MeetingListResponse['body']> => {
    // We can't use useQuery directly here since this is a service, 
    // but we can call the queryFn directly if we want to bypass the hook wrapper 
    // OR just use the meetingsApi wrapper if it had a direct async method.
    // meetingsApi.getMeetings returns an object for useQuery.
    
    // For services, it's better to have direct async methods. 
    // Let's call the queryFn from meetingsApi.getMeetings().
    const options = meetingsApi.getMeetings({ keyword: query, page, size });
    if (!options.queryFn) throw new Error('queryFn not defined');
    
    // @ts-ignore
    return await options.queryFn();
  },

  /**
   * Fetch single meeting detail and parse transcript
   */
  getMeeting: async (id: string): Promise<Meeting> => {
    const options = meetingsApi.getMeeting(id);
    if (!options.queryFn) throw new Error('queryFn not defined');
    
    // @ts-ignore
    const meeting = await options.queryFn();
    
    // If transcript is empty but fullContent exists, parse it
    if ((!meeting.transcript || meeting.transcript.length === 0) && meeting.fullContent) {
      meeting.transcript = meetingService.parseFullContent(meeting.fullContent);
    }
    
    return meeting;
  },

  /**
   * Parse legacy fullContent string into TranscriptSegment array
   */
  parseFullContent: (fullContent: string): TranscriptSegment[] => {
    if (!fullContent) return [];

    const lines = fullContent.split('\n').filter(line => line.trim());
    return lines.map((text, index) => {
      // Simple regex to check if line starts with Speaker Name:
      // Pattern: "Name: Text" or "Name : Text"
      const match = text.match(/^([^:]+)\s*:\s*(.*)$/);
      
      if (match) {
        return {
          speaker: match[1].trim() as any, // In types.ts it's 'user' | 'model', we might need to update types.ts to allow string
          text: match[2].trim(),
          timestamp: 0
        };
      }

      return {
        speaker: `화자 ${(index % 3) + 1}` as any,
        text: text.trim(),
        timestamp: 0
      };
    });
  },

  /**
   * Update meeting data
   */
  updateMeeting: async (id: string, data: Partial<Meeting>): Promise<Meeting> => {
    return meetingsApi.updateMeeting(id, data);
  },

  /**
   * Delete meeting
   */
  deleteMeeting: async (id: string): Promise<void> => {
    await meetingsApi.deleteMeeting(id);
  }
};
