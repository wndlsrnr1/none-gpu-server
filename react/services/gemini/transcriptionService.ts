
import { Type } from "@google/genai";
import { ai, MODELS } from "./client";
import { TranscriptSegment } from "../../types";

export const transcriptionService = {
  /**
   * Transcribes an existing audio file using Native Audio model.
   */
  async transcribeAudioFile(base64Data: string, mimeType: string): Promise<TranscriptSegment[]> {
    const prompt = "Listen to the audio and transcribe the conversation. Return the result as a strictly formatted JSON array where each object has 'speaker' (e.g., 'User', 'Assistant') and 'text'.";

    try {
      const response = await ai.models.generateContent({
        model: MODELS.AUDIO,
        contents: {
          parts: [
            { inlineData: { mimeType, data: base64Data } },
            { text: prompt }
          ]
        },
        config: {
          responseMimeType: "application/json",
          responseSchema: {
            type: Type.ARRAY,
            items: {
              type: Type.OBJECT,
              properties: {
                speaker: { type: Type.STRING },
                text: { type: Type.STRING }
              },
              required: ["speaker", "text"]
            }
          }
        }
      });
      
      const jsonText = response.text || "[]";
      const parsed: Array<{ speaker: string, text: string }> = JSON.parse(jsonText);
      
      return parsed.map((item, index) => ({
        speaker: 'user', // Mapping external roles to local 'user' | 'model' roles
        text: item.speaker ? `[${item.speaker}] ${item.text}` : item.text,
        timestamp: Date.now() + (index * 1000)
      }));

    } catch (error) {
      console.error("Transcription Service Error:", error);
      throw error;
    }

    
  }
};
