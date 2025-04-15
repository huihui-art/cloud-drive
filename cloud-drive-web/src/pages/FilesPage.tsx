import React, { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import {
  Box,
  Typography,
  Button,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Paper,
  IconButton,
  CircularProgress,
  Alert,
  TablePagination,
  Dialog,
  DialogTitle,
  DialogContent,
  DialogContentText,
  DialogActions,
  TextField,
  Fab,
  InputAdornment,
  FormControlLabel,
  Switch,
} from "@mui/material";
import {
  CloudUpload as UploadIcon,
  Delete as DeleteIcon,
  Download as DownloadIcon,
  Edit as EditIcon,
  Search as SearchIcon,
  Share as ShareIcon,
} from "@mui/icons-material";

interface FileInfo {
  id: string;
  filename: string;
  fileSize: number;
  createdAt: string;
  path: string;
}

const FilesPage: React.FC = () => {
  const [files, setFiles] = useState<FileInfo[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [uploading, setUploading] = useState(false);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false);
  const [fileToDelete, setFileToDelete] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const [renameDialogOpen, setRenameDialogOpen] = useState(false);
  const [fileToRename, setFileToRename] = useState<{
    id: string;
    filename: string;
  } | null>(null);
  const [newFilename, setNewFilename] = useState("");
  const [searchQuery, setSearchQuery] = useState("");
  const [shareDialogOpen, setShareDialogOpen] = useState(false);
  const [fileToShare, setFileToShare] = useState<string | null>(null);
  const [expireTime, setExpireTime] = useState<string>("");
  const [sharePassword, setSharePassword] = useState<string>("");
  const [usePassword, setUsePassword] = useState(false);
  const [showPasswordInput, setShowPasswordInput] = useState(false);
  const navigate = useNavigate();

  const handleUnauthorized = () => {
    localStorage.removeItem("token");
    navigate("/login");
  };

  useEffect(() => {
    const token = localStorage.getItem("token");
    if (!token) {
      handleUnauthorized();
      return;
    }
    fetchFiles();
  }, []);

  const fetchFiles = async () => {
    try {
      setLoading(true);
      const token = localStorage.getItem("token");
      if (!token) {
        handleUnauthorized();
        return;
      }

      const response = await fetch("/api/file/list", {
        headers: {
          Authorization: token,
        },
      });

      if (response.status === 401) {
        handleUnauthorized();
        return;
      }

      const data = await response.json();
      if (data.code === 200) {
        setFiles(data.data || []);
      } else if (data.code === 401 || data.code === 403) {
        handleUnauthorized();
      } else {
        setError(data.message || "获取文件列表失败");
      }
    } catch (err) {
      setError("网络错误，请稍后重试");
    } finally {
      setLoading(false);
    }
  };

  const handleUpload = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (!file) return;

    setUploading(true);
    setError("");

    const formData = new FormData();
    formData.append("file", file);

    try {
      const response = await fetch("/api/file/upload", {
        method: "POST",
        headers: {
          Authorization: localStorage.getItem("token") || "",
        },
        body: formData,
      });

      if (response.status === 401) {
        localStorage.removeItem("token");
        navigate("/login");
        return;
      }

      const data = await response.json();
      if (data.code === 200) {
        await fetchFiles();
      } else {
        setError(data.message || "上传失败");
      }
    } catch (err) {
      setError("网络错误，请稍后重试");
    } finally {
      setUploading(false);
    }
  };

  const handleDownload = async (fileId: string, fileName: string) => {
    try {
      const file = files.find((f) => f.id === fileId);
      if (!file) {
        setError("文件不存在");
        return;
      }

      const response = await fetch(
        `/api/file/download?path=${encodeURIComponent(file.path)}`,
        {
          headers: {
            Authorization: localStorage.getItem("token") || "",
          },
        }
      );

      if (response.status === 401) {
        localStorage.removeItem("token");
        navigate("/login");
        return;
      }

      if (!response.ok) {
        throw new Error("下载失败");
      }

      const blob = await response.blob();
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = fileName;
      document.body.appendChild(a);
      a.click();
      window.URL.revokeObjectURL(url);
      document.body.removeChild(a);
    } catch (err) {
      setError("下载失败，请稍后重试");
    }
  };

  const handleDeleteClick = (fileId: string) => {
    setFileToDelete(fileId);
    setDeleteDialogOpen(true);
  };

  const handleDeleteConfirm = async () => {
    if (!fileToDelete) return;

    try {
      const token = localStorage.getItem("token");
      if (!token) {
        handleUnauthorized();
        return;
      }

      const response = await fetch(`/api/file/delete?fileId=${fileToDelete}`, {
        method: "DELETE",
        headers: {
          Authorization: token,
        },
      });

      if (response.status === 401) {
        handleUnauthorized();
        return;
      }

      const data = await response.json();
      if (data.code === 200) {
        setError("");
        await fetchFiles();
        setSuccessMessage("文件删除成功");
        setTimeout(() => {
          setSuccessMessage(null);
        }, 3000);
      } else {
        setError(data.message || "删除失败");
      }
    } catch (err) {
      setError("网络错误，请稍后重试");
    } finally {
      setDeleteDialogOpen(false);
      setFileToDelete(null);
    }
  };

  const handleDeleteCancel = () => {
    setDeleteDialogOpen(false);
    setFileToDelete(null);
  };


  const handleChangePage = (event: unknown, newPage: number) => {
    setPage(newPage);
  };

  const handleChangeRowsPerPage = (
    event: React.ChangeEvent<HTMLInputElement>
  ) => {
    setRowsPerPage(parseInt(event.target.value, 10));
    setPage(0);
  };

  const formatFileSize = (bytes: number): string => {
    if (bytes < 1024) return bytes + " B";
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(2) + " KB";
    return (bytes / (1024 * 1024)).toFixed(2) + " MB";
  };

  const formatDate = (dateString: string): string => {
    return new Date(dateString).toLocaleString("zh-CN", {
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
      second: "2-digit",
    });
  };

  const handleRenameClick = (fileId: string, filename: string) => {
    setFileToRename({ id: fileId, filename });
    setNewFilename(filename);
    setRenameDialogOpen(true);
  };

  const handleRenameCancel = () => {
    setRenameDialogOpen(false);
    setFileToRename(null);
    setNewFilename("");
  };

  const handleRenameConfirm = async () => {
    if (!fileToRename || !newFilename.trim()) return;

    try {
      const token = localStorage.getItem("token");
      if (!token) {
        handleUnauthorized();
        return;
      }

      const response = await fetch(
        `/api/file/rename?fileId=${
          fileToRename.id
        }&newFilename=${encodeURIComponent(newFilename)}`,
        {
          method: "PUT",
          headers: {
            Authorization: token,
          },
        }
      );

      if (response.status === 401) {
        handleUnauthorized();
        return;
      }

      const data = await response.json();
      if (data.code === 200) {
        setError("");
        await fetchFiles();
        setSuccessMessage("文件重命名成功");
        setTimeout(() => {
          setSuccessMessage(null);
        }, 3000);
      } else {
        setError(data.message || "重命名失败");
      }
    } catch (err) {
      setError("网络错误，请稍后重试");
    } finally {
      setRenameDialogOpen(false);
      setFileToRename(null);
      setNewFilename("");
    }
  };

  const handleSearch = async () => {
    if (!searchQuery.trim()) {
      fetchFiles();
      return;
    }

    try {
      setLoading(true);
      const token = localStorage.getItem("token");
      if (!token) {
        handleUnauthorized();
        return;
      }

      const response = await fetch(
        `/api/file/search?keyword=${encodeURIComponent(searchQuery)}`,
        {
          headers: {
            Authorization: token,
          },
        }
      );

      if (response.status === 401) {
        handleUnauthorized();
        return;
      }

      const data = await response.json();
      if (data.code === 200) {
        setFiles(data.data || []);
        setPage(0);
      } else {
        setError(data.message || "搜索失败");
      }
    } catch (err) {
      setError("网络错误，请稍后重试");
    } finally {
      setLoading(false);
    }
  };

  const handleSearchKeyPress = (event: React.KeyboardEvent) => {
    if (event.key === "Enter") {
      handleSearch();
    }
  };

  const generateRandomPassword = () => {
    const chars =
      "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    let password = "";
    for (let i = 0; i < 6; i++) {
      password += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    return password;
  };

  const handleShareClick = (fileId: string) => {
    setFileToShare(fileId);
    const defaultExpireTime = new Date();
    defaultExpireTime.setDate(defaultExpireTime.getDate() + 7);
    setExpireTime(defaultExpireTime.toISOString().slice(0, 16));
    setSharePassword(generateRandomPassword());
    setUsePassword(true);
    setShowPasswordInput(false);
    setShareDialogOpen(true);
  };

  const handleShareCancel = () => {
    setShareDialogOpen(false);
    setFileToShare(null);
    setExpireTime("");
    setSharePassword("");
    setUsePassword(false);
    setShowPasswordInput(false);
  };

  const isValidPassword = (password: string) => {
    return /^[A-Za-z0-9]{6}$/.test(password);
  };

  const handlePasswordChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const value = e.target.value;
    if (value.length <= 6 && /^[A-Za-z0-9]*$/.test(value)) {
      setSharePassword(value);
    }
  };

  const handleShareConfirm = async () => {
    if (
      !fileToShare ||
      !expireTime ||
      (usePassword && !isValidPassword(sharePassword))
    )
      return;

    try {
      const token = localStorage.getItem("token");
      if (!token) {
        handleUnauthorized();
        return;
      }

      let url = `/api/share/create?fileId=${fileToShare}&expireTime=${encodeURIComponent(
        expireTime
      )}`;
      if (usePassword) {
        url += `&password=${encodeURIComponent(sharePassword)}`;
      }

      const response = await fetch(url, {
        method: "POST",
        headers: {
          Authorization: token,
        },
      });

      if (response.status === 401) {
        handleUnauthorized();
        return;
      }

      const data = await response.json();
      if (data.code === 200) {
        setSuccessMessage(
          `文件分享成功${usePassword ? "，密码：" + sharePassword : ""}`
        );
        setTimeout(() => {
          setSuccessMessage(null);
        }, 5000);
      } else {
        setError(data.message || "分享失败");
      }
    } catch (err) {
      setError("网络错误，请稍后重试");
    } finally {
      setShareDialogOpen(false);
      setFileToShare(null);
      setExpireTime("");
      setSharePassword("");
      setUsePassword(false);
      setShowPasswordInput(false);
    }
  };

  return (
    <Box sx={{ position: "relative", minHeight: "100%" }}>
      <Typography variant="h5" component="h2" gutterBottom>
        文件列表
      </Typography>

      {error && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {error}
        </Alert>
      )}

      {successMessage && (
        <Alert severity="success" sx={{ mb: 2 }}>
          {successMessage}
        </Alert>
      )}

      <Paper sx={{ mb: 2, p: 2 }}>
        <Box sx={{ display: "flex", gap: 2 }}>
          <TextField
            fullWidth
            placeholder="搜索文件..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            onKeyPress={handleSearchKeyPress}
            InputProps={{
              startAdornment: (
                <InputAdornment position="start">
                  <SearchIcon />
                </InputAdornment>
              ),
            }}
          />
          <Button
            variant="contained"
            onClick={handleSearch}
            sx={{ minWidth: "120px" }}
          >
            搜索
          </Button>
        </Box>
      </Paper>

      <Paper>
        <TableContainer>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell>文件名</TableCell>
                <TableCell align="right">大小</TableCell>
                <TableCell align="right">上传时间</TableCell>
                <TableCell align="right">操作</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={4} align="center">
                    <CircularProgress />
                  </TableCell>
                </TableRow>
              ) : files.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={4} align="center">
                    暂无文件
                  </TableCell>
                </TableRow>
              ) : (
                files
                  .slice(page * rowsPerPage, page * rowsPerPage + rowsPerPage)
                  .map((file) => (
                    <TableRow key={file.id}>
                      <TableCell>
                        <Box sx={{ display: "flex", alignItems: "center" }}>
                          {file.filename}
                          <IconButton
                            size="small"
                            onClick={() =>
                              handleRenameClick(file.id, file.filename)
                            }
                            sx={{ ml: 1 }}
                          >
                            <EditIcon fontSize="small" />
                          </IconButton>
                        </Box>
                      </TableCell>
                      <TableCell align="right">
                        {formatFileSize(file.fileSize)}
                      </TableCell>
                      <TableCell align="right">
                        {formatDate(file.createdAt)}
                      </TableCell>
                      <TableCell align="right">
                        <IconButton
                          color="primary"
                          onClick={() => handleDownload(file.id, file.filename)}
                        >
                          <DownloadIcon />
                        </IconButton>
                        <IconButton
                          color="primary"
                          onClick={() => handleShareClick(file.id)}
                        >
                          <ShareIcon />
                        </IconButton>
                        <IconButton
                          color="error"
                          onClick={() => handleDeleteClick(file.id)}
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

      <input
        accept="*/*"
        style={{ display: "none" }}
        id="upload-button"
        type="file"
        onChange={handleUpload}
      />
      <label htmlFor="upload-button">
        <Fab
          color="primary"
          component="span"
          aria-label="upload"
          sx={{
            position: "fixed",
            bottom: 24,
            right: 24,
          }}
          disabled={uploading}
        >
          {uploading ? <CircularProgress size={24} /> : <UploadIcon />}
        </Fab>
      </label>

      <Dialog
        open={deleteDialogOpen}
        onClose={handleDeleteCancel}
        aria-labelledby="delete-dialog-title"
        aria-describedby="delete-dialog-description"
      >
        <DialogTitle id="delete-dialog-title">确认删除</DialogTitle>
        <DialogContent>
          <DialogContentText id="delete-dialog-description">
            确定要删除这个文件吗？此操作不可撤销。
          </DialogContentText>
        </DialogContent>
        <DialogActions>
          <Button onClick={handleDeleteCancel} color="primary">
            取消
          </Button>
          <Button onClick={handleDeleteConfirm} color="error" autoFocus>
            删除
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog
        open={renameDialogOpen}
        onClose={handleRenameCancel}
        aria-labelledby="rename-dialog-title"
        aria-describedby="rename-dialog-description"
      >
        <DialogTitle id="rename-dialog-title">重命名文件</DialogTitle>
        <DialogContent>
          <DialogContentText id="rename-dialog-description" sx={{ mb: 2 }}>
            请输入新的文件名
          </DialogContentText>
          <TextField
            autoFocus
            margin="dense"
            label="文件名"
            type="text"
            fullWidth
            value={newFilename}
            onChange={(e) => setNewFilename(e.target.value)}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={handleRenameCancel} color="primary">
            取消
          </Button>
          <Button
            onClick={handleRenameConfirm}
            color="primary"
            disabled={
              !newFilename.trim() || newFilename === fileToRename?.filename
            }
          >
            确认
          </Button>
        </DialogActions>
      </Dialog>

      <Dialog
        open={shareDialogOpen}
        onClose={handleShareCancel}
        aria-labelledby="share-dialog-title"
        aria-describedby="share-dialog-description"
      >
        <DialogTitle id="share-dialog-title">分享文件</DialogTitle>
        <DialogContent>
          <DialogContentText id="share-dialog-description" sx={{ mb: 2 }}>
            请设置文件分享的过期时间
          </DialogContentText>
          <TextField
            margin="dense"
            label="过期时间"
            type="datetime-local"
            fullWidth
            value={expireTime}
            onChange={(e) => setExpireTime(e.target.value)}
            InputLabelProps={{
              shrink: true,
            }}
            sx={{ mb: 2 }}
          />
          <Box sx={{ mb: 2 }}>
            <FormControlLabel
              control={
                <Switch
                  checked={usePassword}
                  onChange={(e) => {
                    setUsePassword(e.target.checked);
                    if (e.target.checked) {
                      setSharePassword(generateRandomPassword());
                      setShowPasswordInput(false);
                    }
                  }}
                />
              }
              label="使用密码保护"
            />
          </Box>
          {usePassword && (
            <Box sx={{ mb: 2 }}>
              <Typography variant="body2" color="textSecondary" sx={{ mb: 1 }}>
                默认生成6位密码：{sharePassword}
              </Typography>
              <Button
                size="small"
                onClick={() => setShowPasswordInput(!showPasswordInput)}
                sx={{ mr: 1 }}
              >
                {showPasswordInput ? "使用默认密码" : "自定义密码"}
              </Button>
              <Button
                size="small"
                onClick={() => setSharePassword(generateRandomPassword())}
              >
                重新生成
              </Button>
              {showPasswordInput && (
                <TextField
                  margin="dense"
                  label="自定义密码"
                  type="text"
                  fullWidth
                  value={sharePassword}
                  onChange={handlePasswordChange}
                  placeholder="请输入6位密码"
                  helperText="密码必须是6位数字或字母的组合"
                  error={
                    sharePassword.length > 0 && !isValidPassword(sharePassword)
                  }
                  sx={{ mt: 2 }}
                />
              )}
            </Box>
          )}
        </DialogContent>
        <DialogActions>
          <Button onClick={handleShareCancel} color="primary">
            取消
          </Button>
          <Button
            onClick={handleShareConfirm}
            color="primary"
            disabled={
              !expireTime || (usePassword && !isValidPassword(sharePassword))
            }
          >
            分享
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
};

export default FilesPage;
