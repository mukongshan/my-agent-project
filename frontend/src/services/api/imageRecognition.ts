/**
 * 图片识别相关 API
 */

import { get, post } from './request';
import { API_BASE_URL, getToken, handleUnauthorized } from './config';

/**
 * 图片识别响应
 */
export interface ImageRecognitionResponse {
  recognitionId: string;
  imageUrl: string;
  description: string;
  status: 'pending' | 'processing' | 'completed' | 'failed';
  createdAt: string;
}

/**
 * 图片识别历史响应（分页）
 */
export interface ImageRecognitionHistoryResponse {
  total: number;
  page: number;
  size: number;
  items: ImageRecognitionResponse[];
}

/**
 * 基于图片的AI对话请求参数
 */
export interface ChatWithImageParams {
  recognitionId: string;
  query?: string;
  sessionId?: string;
}

/**
 * 上传图片并识别
 * @param file 图片文件
 * @param signal 可选的AbortSignal用于取消请求
 */
export async function uploadAndRecognizeImage(
  file: File,
  signal?: AbortSignal
): Promise<ImageRecognitionResponse> {
  const startTime = Date.now();
  const token = getToken();
  const url = `${API_BASE_URL}/image-reco`;

  console.log('[API] [图片识别] 开始上传图片', {
    url,
    fileName: file.name,
    fileSize: `${(file.size / 1024 / 1024).toFixed(2)}MB`,
    fileType: file.type,
    hasToken: !!token,
    hasSignal: !!signal,
    signalAborted: signal?.aborted,
    timestamp: new Date().toISOString()
  });

  const formData = new FormData();
  formData.append('image', file);
  console.log('[API] [图片识别] FormData 已创建', {
    fileName: file.name,
    formDataKeys: Array.from(formData.keys())
  });

  try {
    console.log('[API] [图片识别] 发起 fetch 请求', {
      url,
      method: 'POST',
      hasSignal: !!signal
    });

    const response = await fetch(url, {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${token}`,
      },
      body: formData,
      signal, // 支持取消请求
    });

    const fetchDuration = Date.now() - startTime;
    console.log('[API] [图片识别] fetch 请求完成', {
      url,
      status: response.status,
      statusText: response.statusText,
      ok: response.ok,
      duration: `${fetchDuration}ms`,
      headers: Object.fromEntries(response.headers.entries())
    });

    // 检查请求是否被取消
    if (signal?.aborted) {
      console.warn('[API] [图片识别] 请求已被取消', {
        url,
        duration: `${Date.now() - startTime}ms`
      });
      throw new Error('请求已取消');
    }

    // 检查HTTP状态码
    if (!response.ok) {
      const errorText = await response.text().catch(() => '');
      console.error('[API] [图片识别] HTTP 错误', {
        url,
        status: response.status,
        statusText: response.statusText,
        errorText: errorText.substring(0, 200),
        duration: `${Date.now() - startTime}ms`
      });
      throw new Error(`HTTP错误: ${response.status} - ${errorText || '图片识别失败'}`);
    }

    console.log('[API] [图片识别] 开始解析响应 JSON', { url });
    const result = await response.json();
    const parseDuration = Date.now() - startTime;

    console.log('[API] [图片识别] 响应解析完成', {
      url,
      code: result.code,
      message: result.message,
      hasData: !!result.data,
      dataKeys: result.data ? Object.keys(result.data) : [],
      duration: `${parseDuration}ms`
    });

    if (result.code !== 200) {
      if (result.code === 401) {
        handleUnauthorized();
        throw new Error('请先登录');
      }
      console.error('[API] [图片识别] 业务错误', {
        url,
        code: result.code,
        message: result.message,
        duration: `${Date.now() - startTime}ms`
      });
      throw new Error(result.message || '图片识别失败');
    }

    const totalDuration = Date.now() - startTime;
    console.log('[API] [图片识别] 上传和识别成功', {
      url,
      recognitionId: result.data?.recognitionId,
      imageUrl: result.data?.imageUrl,
      status: result.data?.status,
      description: result.data?.description?.substring(0, 50) + '...',
      totalDuration: `${totalDuration}ms`
    });

    return result.data;
  } catch (error: any) {
    const errorDuration = Date.now() - startTime;
    
    if (error.name === 'AbortError' || error.message === '请求已取消') {
      console.warn('[API] [图片识别] 请求被取消', {
        url,
        errorName: error.name,
        errorMessage: error.message,
        duration: `${errorDuration}ms`
      });
      throw error;
    }

    console.error('[API] [图片识别] 上传和识别失败', {
      url,
      error: {
        name: error.name,
        message: error.message,
        stack: error.stack?.substring(0, 500)
      },
      duration: `${errorDuration}ms`
    });
    
    throw error;
  }
}

/**
 * 获取图片识别历史
 */
export async function getImageRecognitionHistory(params?: {
  status?: string;
  page?: number;
  size?: number;
}): Promise<ImageRecognitionHistoryResponse> {
  const response = await get<ImageRecognitionHistoryResponse>('/image-reco/history', params);
  return response.data;
}

/**
 * 基于图片识别结果进行AI对话（流式）
 */
/** 图片对话流式事件（新后端用 content，兼容 answer） */
export interface ChatWithImageStreamEvent {
  event: 'message' | 'message_end';
  content?: string;
  answer?: string;
  session_id?: string;
  metadata?: any;
}

export function sendAIMessageWithImage(
  params: ChatWithImageParams,
  onMessage: (event: ChatWithImageStreamEvent) => void,
  onError?: (error: Error) => void,
  onComplete?: () => void
): () => void {
  const token = getToken();
  const url = `${API_BASE_URL}/ai/chat/with-image`;

  const controller = new AbortController();

  fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`,
    },
    body: JSON.stringify(params),
    signal: controller.signal,
  })
    .then(async (response) => {
      if (!response.ok) {
        const errorText = await response.text();
        throw new Error(`HTTP error! status: ${response.status}, body: ${errorText}`);
      }
      const contentType = response.headers.get('Content-Type') || '';
      if (contentType.includes('application/json')) {
        const json = await response.json();
        if (json.code === 401) {
          handleUnauthorized();
          throw new Error('请先登录');
        }
        throw new Error(json.message || '请求失败');
      }

      const reader = response.body?.getReader();
      const decoder = new TextDecoder();

      if (!reader) {
        throw new Error('Response body is null');
      }

      let buffer = ''; // 用于累积可能被分割的数据
      let currentDataBuffer = ''; // 当前正在累积的 data: 行内容

      while (true) {
        const { done, value } = await reader.read();
        if (done) {
          // 处理缓冲区中剩余的数据
          if (currentDataBuffer.trim()) {
            try {
              const jsonStr = currentDataBuffer.trim();
              if (jsonStr) {
                const data = JSON.parse(jsonStr);
                onMessage(data);
              }
            } catch (e) {
              console.error('解析 SSE 数据失败（最终缓冲区）:', currentDataBuffer.substring(0, 200), e);
            }
          }
          if (buffer.trim()) {
            const lines = buffer.split('\n');
            for (const line of lines) {
              if (line.startsWith('data:')) {
                try {
                  const jsonStr = line.slice(5).trim();
                  if (jsonStr) {
                    const data = JSON.parse(jsonStr);
                    onMessage(data);
                  }
                } catch (e) {
                  console.error('解析 SSE 数据失败（缓冲区）:', line.substring(0, 200), e);
                }
              }
            }
          }
          onComplete?.();
          break;
        }

        // 解码数据并添加到缓冲区
        buffer += decoder.decode(value, { stream: true });
        
        // 处理缓冲区中的数据
        while (buffer.length > 0) {
          // 查找下一个完整的行（以换行符结尾）
          const newlineIndex = buffer.indexOf('\n');
          
          if (newlineIndex === -1) {
            // 没有找到换行符，说明当前数据不完整，保留在缓冲区中
            break;
          }
          
          // 提取一行数据
          const line = buffer.substring(0, newlineIndex);
          buffer = buffer.substring(newlineIndex + 1);
          
          if (line.startsWith('data:')) {
            // 如果之前有未完成的 data 行，先尝试合并
            if (currentDataBuffer) {
              // 将当前行的内容（去掉 data: 前缀）追加到缓冲区
              const content = line.slice(5); // 去掉 "data:" 前缀
              currentDataBuffer += content;
            } else {
              // 开始新的 data 行
              currentDataBuffer = line.slice(5); // 去掉 "data:" 前缀
            }
            
            // 尝试解析累积的JSON
            try {
              const jsonStr = currentDataBuffer.trim();
              if (jsonStr) {
                // 检查是否是完整的JSON（简单检查：以 { 开头，以 } 结尾，且括号匹配）
                const openBraces = (jsonStr.match(/{/g) || []).length;
                const closeBraces = (jsonStr.match(/}/g) || []).length;
                const openQuotes = (jsonStr.match(/"/g) || []).length;
                
                // 如果括号和引号数量匹配，尝试解析
                if (openBraces === closeBraces && openQuotes % 2 === 0) {
                  try {
                    const data = JSON.parse(jsonStr);
                    onMessage(data);
                    currentDataBuffer = ''; // 解析成功，清空缓冲区
                  } catch (parseError: any) {
                    // JSON解析失败，可能是数据仍然不完整，继续累积
                    // 只在调试时记录
                    if (parseError.message.includes('Unterminated') || parseError.message.includes('Unexpected token')) {
                      // 这是预期的错误，数据可能还在传输中
                      continue;
                    } else {
                      console.error('解析 SSE JSON 失败:', {
                        error: parseError.message,
                        jsonStr: jsonStr.substring(0, 200),
                        jsonLength: jsonStr.length
                      });
                      // 如果错误不是"未完成"类型的，清空缓冲区继续
                      currentDataBuffer = '';
                    }
                  }
                }
                // 如果括号或引号不匹配，继续累积数据
              }
            } catch (e) {
              console.error('处理 SSE data 行失败:', currentDataBuffer.substring(0, 200), e);
              currentDataBuffer = ''; // 出错时清空缓冲区
            }
          } else if (currentDataBuffer && line.trim()) {
            // 如果当前有未完成的 data 行，且当前行不是以 data: 开头，可能是 data 行的继续
            // 将当前行追加到缓冲区
            currentDataBuffer += line;
            
            // 尝试解析合并后的数据
            try {
              const jsonStr = currentDataBuffer.trim();
              if (jsonStr) {
                const openBraces = (jsonStr.match(/{/g) || []).length;
                const closeBraces = (jsonStr.match(/}/g) || []).length;
                const openQuotes = (jsonStr.match(/"/g) || []).length;
                
                if (openBraces === closeBraces && openQuotes % 2 === 0) {
                  try {
                    const data = JSON.parse(jsonStr);
                    onMessage(data);
                    currentDataBuffer = '';
                  } catch (parseError: any) {
                    if (!parseError.message.includes('Unterminated') && !parseError.message.includes('Unexpected token')) {
                      console.error('解析合并后的 JSON 失败:', parseError.message);
                      currentDataBuffer = '';
                    }
                  }
                }
              }
            } catch (e) {
              // 继续累积
            }
          }
        }
      }
    })
    .catch((error) => {
      if (error.name !== 'AbortError') {
        onError?.(error);
      }
    });

  // 返回取消函数
  return () => controller.abort();
}
