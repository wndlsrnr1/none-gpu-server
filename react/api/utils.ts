
/**
 * API Response Utility
 */
export const normalizeResponse = <T>(data: any): T => {
  // If data is null or undefined
  if (!data) return data;

  // Extract body if it exists (Wrapped format)
  const body = data.body !== undefined ? data.body : data;
  
  // Extract error info
  const errorCode = data.errorCode;
  const errorMessage = data.errorMessage;

  // Determine success: no errorCode, or a success-like errorCode string
  const isSuccess = !errorCode || 
                    errorCode === 'SUCCESS' || 
                    errorCode === 'null' || 
                    errorCode === 'OK';

  if (!isSuccess) {
    const error = new Error(errorMessage || `Request failed with code: ${errorCode}`);
    (error as any).errorCode = errorCode;
    throw error;
  }

  return body;
};

/**
 * Handle Auth Errors specifically for mapping to user-friendly messages
 */
export const handleAuthError = (error: any): never => {
  const status = error.response?.status;
  const originalMessage = error.response?.data?.errorMessage || error.message;
  
  // If it's an authentication failure (Wrong credentials)
  if (status === 401 || status === 403 || originalMessage?.includes('권한')) {
    const newError = new Error('비밀번호 또는 아이디를 확인해주세요');
    (newError as any).isAuthError = true;
    (newError as any).status = status;
    throw newError;
  }

  throw error;
};
