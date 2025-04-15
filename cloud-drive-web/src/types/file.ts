export interface FileInfo {
  id: string;
  filename: string;
  fileSize: number;
  createdAt: string;
  path: string;
}

export interface PaginationState {
  page: number;
  rowsPerPage: number;
  count: number;
}

export interface PaginationHandlers {
  handlePageChange: (event: unknown, newPage: number) => void;
  handleRowsPerPageChange: (event: React.ChangeEvent<HTMLInputElement>) => void;
} 