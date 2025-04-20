import React, { useState, useEffect, useRef } from 'react';
import { useParams } from 'react-router-dom';
import {
  Box,
  Typography,
  Paper,
  TextField,
  Button,
  CircularProgress,
  Alert,
  List,
  ListItem,
  ListItemText,
  Divider,
} from '@mui/material';
import { accessShareWithPassword, accessShareWithToken, downloadSharedFile, ShareAccessResponse } from '../services/fileApi';
import { formatFileSize, formatDate } from '../utils/formatters';

const ShareAccessPage: React.FC = () => {
  const { shareCode } = useParams<{ shareCode: string }>();
  console.log('ShareAccessPage mounted, shareCode:', shareCode);

  const [fileInfo, setFileInfo] = useState<ShareAccessResponse['data'] | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [password, setPassword] = useState('');
  const [showPasswordInput, setShowPasswordInput] = useState(false);
  const isMountedRef = useRef(false);
  const hasInitializedRef = useRef(false);

  // 获取指定分享的 token
  const getShareToken = (code: string): string => {
    const cookie = document.cookie
      .split('; ')
      .find(row => row.startsWith(`share_token_${code} `));
    return cookie ? cookie.split(' ')[1] : '';
  };

  // 设置指定分享的 token
  const setShareToken = (code: string, token: string) => {
    document.cookie = `share_token_${code} ${code}:${token}; path=/; max-age=86400`; // 24小时过期
  };

  // 清除指定分享的 token
  const clearShareToken = (code: string) => {
    document.cookie = `share_token_${code} ; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/;`;
  };

  useEffect(() => {
    console.log('useEffect triggered, shareCode:', shareCode);
    if (shareCode && !hasInitializedRef.current) {
      hasInitializedRef.current = true;
      accessWithToken();
    }

    return () => {
      isMountedRef.current = false;
    };
  }, [shareCode]);

  const accessWithToken = async () => {
    if (isMountedRef.current) return;
    isMountedRef.current = true;
    
    console.log('Accessing with token');
    try {
      setLoading(true);
      setError(null);
      
      // 获取对应分享的 token
      const token = getShareToken(shareCode!);
      console.log('Using token for share:', shareCode, 'token:', token);
      
      const response = await accessShareWithToken(shareCode!, token);
      console.log('Access with token response:', response);
      
      if (response.code === 200) {
        setFileInfo(response.data);
        setShowPasswordInput(false);
      } else {
        // 任何非 200 的响应都显示密码输入框，并清除对应的 token
        clearShareToken(shareCode!);
        setShowPasswordInput(true);
      }
    } catch (err) {
      console.error('Access with token error:', err);
      // 任何错误都显示密码输入框，并清除对应的 token
      clearShareToken(shareCode!);
      setShowPasswordInput(true);
    } finally {
      setLoading(false);
      isMountedRef.current = false;
    }
  };

  const handlePasswordSubmit = async () => {
    try {
      setLoading(true);
      setError(null);
      const response = await accessShareWithPassword(shareCode!, password);
      console.log('Password access response:', response);
      
      if (response.code === 200) {
        setFileInfo(response.data);
        setShowPasswordInput(false);
        
        // 成功输入密码后，保存对应分享的 token
        if (response.data.token) {
          console.log('Saving token for share:', shareCode, 'token:', response.data.token);
          setShareToken(shareCode!, response.data.token);
        }
      } else {
        throw new Error(response.message || '密码验证失败');
      }
    } catch (err) {
      console.error('Password access error:', err);
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('密码验证失败');
      }
    } finally {
      setLoading(false);
    }
  };

  const handleDownload = async () => {
    if (!fileInfo) {
      console.error('Download failed: missing fileInfo');
      setError('下载失败：缺少必要信息');
      return;
    }
    
    try {
      setLoading(true);
      setError(null);
      console.log('Starting download');
      await downloadSharedFile(shareCode!, '', fileInfo.filename);
    } catch (err) {
      console.error('Download error:', err);
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError('下载失败');
      }
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>
        <CircularProgress />
      </Box>
    );
  }

  if (error && !showPasswordInput) {
    return (
      <Box sx={{ p: 3 }}>
        <Alert severity="error">{error}</Alert>
      </Box>
    );
  }

  if (!fileInfo && !showPasswordInput) {
    return (
      <Box sx={{ p: 3 }}>
        <Alert severity="error">文件不存在或已被删除</Alert>
      </Box>
    );
  }

  return (
    <Box sx={{ p: 3 }}>
      <Typography variant="h5" component="h2" gutterBottom>
        分享文件访问
      </Typography>

      <Paper sx={{ p: 3, maxWidth: 600, mx: 'auto' }}>
        {showPasswordInput ? (
          <>
            <Typography variant="h6" gutterBottom>
              请输入访问密码
            </Typography>
            <TextField
              fullWidth
              label="密码"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              sx={{ mb: 2 }}
            />
            <Button
              variant="contained"
              onClick={handlePasswordSubmit}
              disabled={!password}
            >
              确认
            </Button>
          </>
        ) : fileInfo ? (
          <>
            <Typography variant="h6" gutterBottom>
              文件名：{fileInfo.filename}
            </Typography>
            <List>
              <ListItem>
                <ListItemText
                  primary="文件大小"
                  secondary={formatFileSize(fileInfo.fileSize)}
                />
              </ListItem>
              <Divider />
              <ListItem>
                <ListItemText
                  primary="访问次数"
                  secondary={fileInfo.visitCount}
                />
              </ListItem>
              <Divider />
              <ListItem>
                <ListItemText
                  primary="创建时间"
                  secondary={formatDate(fileInfo.createTime)}
                />
              </ListItem>
              <Divider />
              <ListItem>
                <ListItemText
                  primary="过期时间"
                  secondary={formatDate(fileInfo.expireTime)}
                />
              </ListItem>
              <Divider />
              <ListItem>
                <ListItemText
                  primary="状态"
                  secondary={fileInfo.isExpired ? '已过期' : '有效'}
                />
              </ListItem>
            </List>
            <Button
              variant="contained"
              color="primary"
              onClick={handleDownload}
              sx={{ mt: 2 }}
            >
              下载文件
            </Button>
          </>
        ) : null}
      </Paper>
    </Box>
  );
};

export default ShareAccessPage; 