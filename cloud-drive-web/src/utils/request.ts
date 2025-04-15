import { NavigateFunction } from 'react-router-dom';

let navigate: NavigateFunction;

export const setNavigate = (nav: NavigateFunction) => {
  navigate = nav;
};

const handleUnauthorized = () => {
  if (!navigate) {
    console.error('Navigation function not set');
    window.location.href = '/login'; // 降级处理：如果 navigate 不可用，使用原生跳转
    return;
  }
  
  localStorage.removeItem('token');
  navigate('/login', { replace: true });
};

interface ApiResponse<T> {
  code: number;
  data: T;
  message?: string;
}

export const request = async <T>(
  url: string, 
  options: RequestInit & { responseType?: 'json' | 'blob' } = {}
): Promise<T> => {
  const { responseType = 'json', ...fetchOptions } = options;

  // 添加 token
  const token = localStorage.getItem('token');
  if (!token) {
    handleUnauthorized();
    throw new Error('未登录');
  }

  const headers = {
    ...fetchOptions.headers,
    'Authorization': token,
  };

  try {
    const response = await fetch(url, { ...fetchOptions, headers });
    
    // 处理 401 未授权错误
    if (response.status === 401) {
      handleUnauthorized();
      throw new Error('未授权');
    }

    // 处理其他错误
    if (!response.ok) {
      throw new Error(response.statusText || '请求失败');
    }

    // 根据 responseType 处理响应
    if (responseType === 'blob') {
      return response.blob() as Promise<T>;
    }

    const data: ApiResponse<T> = await response.json();
    
    // 处理业务层面的未授权错误
    if (data.code === 401) {
      handleUnauthorized();
      throw new Error('未授权');
    }

    if (data.code !== 200) {
      throw new Error(data.message || '请求失败');
    }

    return data.data;
  } catch (error) {
    if (error instanceof Error) {
      if (error.message.includes('未授权') || error.message.includes('未登录')) {
        handleUnauthorized();
      }
    }
    throw error;
  }
}; 