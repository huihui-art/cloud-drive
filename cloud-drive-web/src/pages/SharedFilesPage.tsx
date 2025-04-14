import React, { useState, useEffect } from 'react';
import {
  Box,
  Typography,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Paper,
  CircularProgress,
  Alert,
  TablePagination,
  Chip,
} from '@mui/material';

interface SharedFile {
  shareCode: string;
  expireTime: string;
  hasPassword: boolean;
  fileId: number;
  filename: string;
  fileSize: number;
  createTime: string;
  visitCount: number;
  isExpired: boolean;
}

const SharedFilesPage: React.FC = () => {
  const [files, setFiles] = useState<SharedFile[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);

  const fetchSharedFiles = async () => {
    try {
      setLoading(true);
      const token = localStorage.getItem('token');
      if (!token) {
        handleUnauthorized();
        return;
      }

      const response = await fetch('/api/share/list', {
        headers: {
          'Authorization': token,
        },
      });

      if (response.status === 401) {
        handleUnauthorized();
        return;
      }

      const data = await response.json();
      if (data.code === 200) {
        setFiles(data.data || []);
      } else {
        setError(data.message || '获取分享文件列表失败');
      }
    } catch (err) {
      setError('网络错误，请稍后重试');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchSharedFiles();
  }, []);

  const handleUnauthorized = () => {
    localStorage.removeItem('token');
    window.location.href = '/login';
  };

  const handleChangePage = (event: unknown, newPage: number) => {
    setPage(newPage);
  };

  const handleChangeRowsPerPage = (event: React.ChangeEvent<HTMLInputElement>) => {
    setRowsPerPage(parseInt(event.target.value, 10));
    setPage(0);
  };

  const formatDate = (dateString: string): string => {
    return new Date(dateString).toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  return (
    <Box sx={{ p: 3 }}>
      <Typography variant="h5" component="h2" gutterBottom>
        我的分享
      </Typography>

      {error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {error}
        </Alert>
      )}

      <Paper>
        <TableContainer sx={{ mt: 2 }}>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>文件名</TableCell>
                <TableCell align="right">访问次数</TableCell>
                <TableCell align="right">分享时间</TableCell>
                <TableCell align="right">过期时间</TableCell>
                <TableCell align="center">访问密码</TableCell>
                <TableCell align="right">状态</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={6} align="center">
                    <CircularProgress />
                  </TableCell>
                </TableRow>
              ) : files.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={6} align="center">
                    暂无分享文件
                  </TableCell>
                </TableRow>
              ) : (
                files
                  .slice(page * rowsPerPage, page * rowsPerPage + rowsPerPage)
                  .map((file) => (
                    <TableRow key={file.shareCode}>
                      <TableCell>{file.filename}</TableCell>
                      <TableCell align="right">{file.visitCount}</TableCell>
                      <TableCell align="right">{formatDate(file.createTime)}</TableCell>
                      <TableCell align="right">{formatDate(file.expireTime)}</TableCell>
                      <TableCell align="center">
                        <Chip
                          label={file.hasPassword ? "有密码" : "无密码"}
                          color={file.hasPassword ? "primary" : "default"}
                          size="small"
                        />
                      </TableCell>
                      <TableCell align="right">
                        <Chip
                          label={file.isExpired ? "已过期" : "有效"}
                          color={file.isExpired ? "error" : "success"}
                          size="small"
                        />
                      </TableCell>
                    </TableRow>
                  ))
              )}
            </TableBody>
          </Table>
          <TablePagination
            rowsPerPageOptions={[5, 10, 25]}
            component="div"
            count={files.length}
            rowsPerPage={rowsPerPage}
            page={page}
            onPageChange={handleChangePage}
            onRowsPerPageChange={handleChangeRowsPerPage}
          />
        </TableContainer>
      </Paper>
    </Box>
  );
};

export default SharedFilesPage; 