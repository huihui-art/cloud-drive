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
  IconButton,
} from '@mui/material';
import DeleteIcon from '@mui/icons-material/Delete';
import { getSharedFiles, cancelShare } from '../services/fileApi';
import ConfirmationDialog from '../components/ConfirmationDialog';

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
  const [selectedShare, setSelectedShare] = useState<SharedFile | null>(null);
  const [confirmOpen, setConfirmOpen] = useState(false);

  const fetchSharedFiles = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await getSharedFiles();
      setFiles(data);
    } catch (err) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('网络错误，请稍后重试');
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchSharedFiles();
  }, []);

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

  const handleCancelShare = async (shareCode: string) => {
    try {
      await cancelShare(shareCode);
      await fetchSharedFiles();
    } catch (err) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('取消分享失败，请稍后重试');
      }
    }
  };

  const handleConfirmOpen = (file: SharedFile) => {
    setSelectedShare(file);
    setConfirmOpen(true);
  };

  const handleConfirmClose = () => {
    setConfirmOpen(false);
    setSelectedShare(null);
  };

  const handleConfirmCancel = async () => {
    if (selectedShare) {
      await handleCancelShare(selectedShare.shareCode);
      handleConfirmClose();
    }
  };

  return (
    <Box sx={{ position: "relative", minHeight: "100%" }}>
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
                <TableCell align="right">操作</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={7} align="center">
                    <CircularProgress />
                  </TableCell>
                </TableRow>
              ) : files.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7} align="center">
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
                      <TableCell align="right">
                        <IconButton
                          onClick={() => handleConfirmOpen(file)}
                          disabled={file.isExpired}
                          color="error"
                        >
                          <DeleteIcon />
                        </IconButton>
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

      <ConfirmationDialog
        open={confirmOpen}
        title="确认取消分享"
        contentText={`确定要取消分享文件 "${selectedShare?.filename}" 吗？此操作不可撤销。`}
        onClose={handleConfirmClose}
        onConfirm={handleConfirmCancel}
      />
    </Box>
  );
};

export default SharedFilesPage; 