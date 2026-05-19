import { RestResponse } from "../types";

function hasEnvelope<T>(data: unknown): data is RestResponse<T> {
  return typeof data === "object" && data !== null && "body" in data;
}

export function normalizeResponse<T>(data: unknown): T {
  if (hasEnvelope<T>(data)) {
    if (data.errorCode) {
      throw new Error(data.errorMessage ?? `요청 처리 중 오류가 발생했습니다. (${data.errorCode})`);
    }

    return data.body;
  }

  return data as T;
}

export function normalizeVoidResponse(data: unknown): void {
  if (hasEnvelope<null>(data) && data.errorCode) {
    throw new Error(data.errorMessage ?? `요청 처리 중 오류가 발생했습니다. (${data.errorCode})`);
  }
}
