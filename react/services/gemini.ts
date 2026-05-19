
import { transcriptionService } from "./gemini/transcriptionService";
import { summaryService } from "./gemini/summaryService";
import { TranscriptSegment } from "../types";

/**
 * Gemini Service Facade.
 * Coordinates between specialized transcription, summary, and live services.
 */
class GeminiFacade {

  /**
   * Transcribe static audio file.
   */
  async transcribeAudioFile(base64Data: string, mimeType: string): Promise<TranscriptSegment[]> {
    return transcriptionService.transcribeAudioFile(base64Data, mimeType);
  }

  /**
   * Generate summarized meeting notes.
   */
  async generateMeetingSummary(transcriptText: string, templatePrompt: string): Promise<string> {
    return summaryService.generateSummary(transcriptText, templatePrompt);
  }

  /**
   * Disconnect active live session (No-op since live session is moved to SttService)
   */
  async disconnect() {
    // No-op
  }
}

export const geminiService = new GeminiFacade();
