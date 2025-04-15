import { FileInfo } from '../types/file';

const BASE_URL = '/api/file';

const getAuthHeader = () => {
  const token = localStorage.getItem("token");
  if (!token) {
    throw new Error("No token found");
  }
  return { Authorization: token };
};

const handleResponse = async (response: Response) => {
  if (response.status === 401) {
    localStorage.removeItem("token");
    window.location.href = "/login";
    return null;
  }

  const data = await response.json();
  if (data.code === 200) {
    return data.data;
  }
  throw new Error(data.message || "请求失败");
};

export const fetchFiles = async (): Promise<FileInfo[]> => {
  const response = await fetch(`${BASE_URL}/list`, {
    headers: getAuthHeader(),
  });
  return handleResponse(response);
};

export const uploadFile = async (file: File): Promise<FileInfo> => {
  const formData = new FormData();
  formData.append("file", file);

  const response = await fetch(`${BASE_URL}/upload`, {
    method: "POST",
    headers: getAuthHeader(),
    body: formData,
  });
  return handleResponse(response);
};

export const downloadFile = async (path: string, filename: string): Promise<void> => {
  const response = await fetch(
    `${BASE_URL}/download?path=${encodeURIComponent(path)}`,
    {
      headers: getAuthHeader(),
    }
  );

  if (!response.ok) {
    throw new Error("下载失败");
  }

  const blob = await response.blob();
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  window.URL.revokeObjectURL(url);
  document.body.removeChild(a);
};

export const deleteFile = async (fileId: string): Promise<void> => {
  const response = await fetch(`${BASE_URL}/delete?fileId=${fileId}`, {
    method: "DELETE",
    headers: getAuthHeader(),
  });
  return handleResponse(response);
};

export const renameFile = async (fileId: string, newFilename: string): Promise<void> => {
  const response = await fetch(
    `${BASE_URL}/rename?fileId=${fileId}&newFilename=${encodeURIComponent(newFilename)}`,
    {
      method: "PUT",
      headers: getAuthHeader(),
    }
  );
  return handleResponse(response);
};

export const searchFiles = async (keyword: string): Promise<FileInfo[]> => {
  const response = await fetch(
    `${BASE_URL}/search?keyword=${encodeURIComponent(keyword)}`,
    {
      headers: getAuthHeader(),
    }
  );
  return handleResponse(response);
};

export const shareFile = async (
  fileId: string,
  expireTime: string,
  password?: string
): Promise<{ shareCode: string }> => {
  let url = `${BASE_URL}/share/create?fileId=${fileId}&expireTime=${encodeURIComponent(expireTime)}`;
  if (password) {
    url += `&password=${encodeURIComponent(password)}`;
  }

  const response = await fetch(url, {
    method: "POST",
    headers: getAuthHeader(),
  });
  return handleResponse(response);
}; 