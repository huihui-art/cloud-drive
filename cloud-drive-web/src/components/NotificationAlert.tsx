/**
 * 通知提醒组件
 * 用于显示错误或成功消息
 */
import React from 'react';
import { Alert } from '@mui/material';

interface NotificationAlertProps {
  error: string | null;
  success: string | null;
  clearError: () => void;
}

const NotificationAlert: React.FC<NotificationAlertProps> = ({
  error,
  success,
  clearError,
}) => {
  if (!error && !success) return null;

  return (
    <>
      {error && (
        <Alert severity="error" sx={{ mb: 2 }} onClose={clearError}>
          {error}
        </Alert>
      )}
      {success && (
        <Alert severity="success" sx={{ mb: 2 }}>
          {success}
        </Alert>
      )}
    </>
  );
};

export default NotificationAlert; 