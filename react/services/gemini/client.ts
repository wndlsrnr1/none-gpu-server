
import { GoogleGenAI } from "@google/genai";

/**
 * Centralized Gemini Client.
 * Uses process.env.API_KEY injected by the environment.
 */
// The API key must be obtained exclusively from the environment variable process.env.API_KEY.
export const ai = new GoogleGenAI({ apiKey: process.env.API_KEY });

export const MODELS = {
  AUDIO: 'gemini-2.5-flash-native-audio-preview-12-2025',
  TEXT: 'gemini-3-flash-preview',
} as const;
