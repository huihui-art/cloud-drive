import { FileInfo, ShareInfo } from '../types/file';
import { request } from '../utils/request';

const API_BASE_URL = '/api';

export const fetchFiles = async (parentId?: number): Promise<FileInfo[]> => {
  const url = new URL(`${API_BASE_URL}/files`, window.location.origin);
  if (parentId !== undefined) {
    url.searchParams.append('parentId', parentId.toString());
  }

  return request<FileInfo[]>(url.toString());
};

export const uploadFile = async (file: File, parentId?: number): Promise<string> => {
  const formData = new FormData();
  formData.append("file", file);
  if (parentId !== undefined) {
    formData.append("parentId", parentId.toString());
  }

  return request<string>(`${API_BASE_URL}/files`, {
    method: "POST",
    body: formData,
  });
};

export const downloadFile = async (fileId: number, originalFilename: string): Promise<void> => {
  const blob = await request<Blob>(`${API_BASE_URL}/files/${fileId}/content`, {
    responseType: 'blob'
  });

  const url = window.URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = originalFilename;
  document.body.appendChild(a);
  a.click();
  window.URL.revokeObjectURL(url);
  document.body.removeChild(a);
};

export const deleteFile = async (fileId: number): Promise<void> => {
  return request<void>(`${API_BASE_URL}/files/${fileId}`, {
    method: "DELETE",
  });
};

export const renameFile = async (fileId: number, newFilename: string): Promise<void> => {
  return request<void>(`${API_BASE_URL}/files/${fileId}/name`, {
    method: "PATCH",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ newFilename }),
  });
};

export const searchFiles = async (keyword: string): Promise<FileInfo[]> => {
  return request<FileInfo[]>(
    `${API_BASE_URL}/files/search?keyword=${encodeURIComponent(keyword)}`
  );
};

export const shareFile = async (
  fileId: number,
  expireTime: string,
  password?: string
): Promise<ShareInfo> => {
  return request<ShareInfo>(`${API_BASE_URL}/shares`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      fileId,
      expireTime,
      password,
    }),
  });
};

export const getSharedFiles = async (): Promise<ShareInfo[]> => {
  return request<ShareInfo[]>(`${API_BASE_URL}/shares`);
};

export const getShareInfo = async (shareCode: string, password?: string): Promise<ShareInfo> => {
  const url = new URL(`${API_BASE_URL}/shares/${shareCode}`, window.location.origin);
  if (password) {
    url.searchParams.append('password', password);
  }

  return request<ShareInfo>(url.toString());
};

export const cancelShare = async (shareCode: string): Promise<void> => {
  return request<void>(`${API_BASE_URL}/shares/${shareCode}`, {
    method: "DELETE",
  });
};

export interface ShareAccessResponse {
  code: number;
  message: string;
  data: {
    shareCode: string;
    expireTime: string;
    hasPassword: boolean;
    fileId: number;
    filename: string;
    fileSize: number;
    createTime: string;
    visitCount: number;
    isExpired: boolean;
    token?: string;
  };
}

export const accessShareWithToken = async (shareCode: string, token: string): Promise<ShareAccessResponse> => {
  console.log('Accessing share with token');
  const response = await fetch(`${API_BASE_URL}/shares/${shareCode}`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "Authorization": token ? `${shareCode}:${token}` : ''
    },
    credentials: 'include'
  });

  const data = await response.json();
  console.log('Access response:', data);
  
  if (!response.ok && response.status !== 404) {
    throw new Error(`访问失败: ${response.status} ${response.statusText}`);
  }
  
  return data;
};

export const accessShareWithPassword = async (shareCode: string, password: string): Promise<ShareAccessResponse> => {
  console.log('Accessing share with password');
  const response = await fetch(`${API_BASE_URL}/shares/${shareCode}/verification`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ password }),
    credentials: 'include'
  });

  const data = await response.json();
  console.log('Access response:', data);
  
  if (!response.ok && response.status !== 404) {
    throw new Error(`访问失败: ${response.status} ${response.statusText}`);
  }
  
  return data;
};

export const downloadSharedFile = async (shareCode: string, token: string, originalFilename: string): Promise<void> => {
  try {
    console.log('Downloading file with shareCode:', shareCode);
    const response = await fetch(`${API_BASE_URL}/shares/${shareCode}/content`, {
      method: "GET",
      headers: {
        "Content-Type": "application/json",
        "Authorization": token ? `${shareCode}:${token}` : ''
      },
    });

    if (!response.ok) {
      if (response.status === 404) {
        throw new Error('原文件已经被删除');
      }
      throw new Error(`下载失败: ${response.status} ${response.statusText}`);
    }

    const blob = await response.blob();
    console.log('File blob received:', blob);

    const url = window.URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = originalFilename;
    document.body.appendChild(a);
    a.click();
    window.URL.revokeObjectURL(url);
    document.body.removeChild(a);
  } catch (error) {
    console.error('Download error:', error);
    throw error;
  }
}; 