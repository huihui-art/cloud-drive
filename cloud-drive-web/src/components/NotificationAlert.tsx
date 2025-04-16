import React from 'react';
import { Alert } from '@mui/material';

interface NotificationAlertProps {
  error: string | null;
  success: string | null;
  clearError: () => void;
}
/* 通知提示组件 */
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