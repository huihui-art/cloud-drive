import React, { useState, useEffect, useRef } from 'react';
import { useParams } from 'react-router-dom';
import {
  Box,
  Typography,
  Paper,
  TextField,
  Button,
  CircularProgress,
  List,
  ListItem,
  ListItemText,
  Divider,
} from '@mui/material';
import { accessShareWithPassword, accessShareWithToken, ShareAccessResponse, downloadSharedFile } from '../services/fileApi';
import { formatFileSize, formatDate } from '../utils/formatters';
import NotificationAlert from '../components/NotificationAlert';

const ShareAccessPage: React.FC = () => {
  const { shareCode } = useParams<{ shareCode: string }>();
  console.log('ShareAccessPage mounted, shareCode:', shareCode);

  const [fileInfo, setFileInfo] = useState<ShareAccessResponse['data'] | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [password, setPassword] = useState('');
  const [showPasswordInput, setShowPasswordInput] = useState(false);
  const isMountedRef = useRef(false);
  const hasInitializedRef = useRef(false);

  // 获取指定分享的 token
  const getShareToken = (code: string): string => {
    const cookies = document.cookie.split('; ');
    console.log('All cookies:', cookies);
    
    // 查找匹配的 cookie
    const cookie = cookies.find(c => {
      const [name] = c.split('=');
      return name === `share_token_${code}`;
    });
    
    if (!cookie) {
      console.log('No matching cookie found');
      return '';
    }
    
    // 提取 token 值（格式：share_token_xxx=token）
    const token = cookie.split('=')[1];
    console.log('Extracted token:', token);
    return token;
  };

  // 设置指定分享的 token
  const setShareToken = (code: string, token: string) => {
    document.cookie = `share_token_${code}=${token}; path=/; max-age=86400`; // 24小时过期
  };

  // 清除指定分享的 token
  const clearShareToken = (code: string) => {
    document.cookie = `share_token_${code}=; expires=Thu, 01 Jan 1970 00:00:00 UTC; path=/;`;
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
        // 如果响应中有新的 token，更新 cookie
        if (response.data.token) {
          console.log('Updating token for share:', shareCode, 'new token:', response.data.token);
          setShareToken(shareCode!, response.data.token);
        }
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
      setError('下载失败：缺少必要信息');
      return;
    }
    
    try {
      setLoading(true);
      setError(null);
      console.log('Starting download');

      // 获取分享 token
      const token = getShareToken(shareCode!);
      console.log('Token for download:', token);
      if (!token) {
        setError('下载失败：缺少访问令牌');
        return;
      }

      await downloadSharedFile(shareCode!, token, fileInfo.filename);
      setSuccess('文件下载成功');

    } catch (err) {
      console.error('Download error:', err);
      setError(err instanceof Error ? err.message : '下载失败');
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

  if (!fileInfo && !showPasswordInput) {
    return (
      <Box sx={{ p: 3 }}>
        <NotificationAlert
          error="文件不存在或已被删除"
          success={null}
          clearError={() => setError(null)}
        />
      </Box>
    );
  }

  return (
    <Box sx={{ p: 3 }}>
      <Typography variant="h5" component="h2" gutterBottom>
        分享文件访问
      </Typography>

      <NotificationAlert
        error={error}
        success={success}
        clearError={() => setError(null)}
      />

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