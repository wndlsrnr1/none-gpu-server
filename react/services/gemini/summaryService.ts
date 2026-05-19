
import { ai, MODELS } from "./client";

export const summaryService = {
  /**
   * Generates a meeting summary based on transcript and template prompt.
   */
  async generateSummary(transcriptText: string, templatePrompt: string): Promise<string> {
    const systemInstruction = `
      당신은 전문적인 비즈니스 회의 요약 전문가입니다.
      아래 제공되는 회의 녹취록을 분석하여 요청된 양식에 따라 핵심 내용을 정리해 주세요.
      
      요청 양식 및 목표: ${templatePrompt}
      
      결과물 규칙:
      - 반드시 한국어로 작성할 것.
      - 명확한 Markdown 헤더와 체계적인 불렛 포인트를 사용할 것.
      - 회의의 핵심 결정 사항과 향후 일정을 강조할 것.
    `;

    try {
      const response = await ai.models.generateContent({
        model: MODELS.TEXT,
        contents: `녹취록 내용:\n${transcriptText}`,
        config: {
          systemInstruction,
          temperature: 0.3,
        }
      });
      return response.text || "요약을 생성할 수 없습니다.";
    } catch (error) {
      console.error("Summary Service Error:", error);
      throw error;
    }
  }
};
