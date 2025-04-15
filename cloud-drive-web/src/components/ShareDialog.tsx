/**
 * 文件分享对话框组件
 */
import React, { useState, useEffect } from 'react';
import {
  Dialog,
  DialogTitle,
  DialogContent,
  DialogContentText,
  DialogActions,
  Button,
  TextField,
  Box,
  Typography,
  FormControlLabel,
  Switch,
} from '@mui/material';
import { generateRandomPassword, isValidPassword } from '../utils/formatters';
    
interface ShareDialogProps {
  open: boolean;
  onClose: () => void;
  onConfirm: (expireTime: string, password?: string) => void;
  fileId: number;
}

const ShareDialog: React.FC<ShareDialogProps> = ({
  open,
  onClose,
  onConfirm,
}) => {
  const [expireTime, setExpireTime] = useState('');
  const [usePassword, setUsePassword] = useState(false);
  const [showPasswordInput, setShowPasswordInput] = useState(false);
  const [sharePassword, setSharePassword] = useState('');

  useEffect(() => {
    if (open) {
      const defaultExpireTime = new Date();
      defaultExpireTime.setDate(defaultExpireTime.getDate() + 7);
      setExpireTime(defaultExpireTime.toISOString().slice(0, 16));
      setSharePassword(generateRandomPassword());
      setUsePassword(true);
      setShowPasswordInput(false);
    }
  }, [open]);

  const handlePasswordChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const value = e.target.value;
    if (value.length <= 6 && /^[A-Za-z0-9]*$/.test(value)) {
      setSharePassword(value);
    }
  };

  const handleConfirm = () => {
    if (!expireTime || (usePassword && !isValidPassword(sharePassword))) return;
    onConfirm(expireTime, usePassword ? sharePassword : undefined);
  };

  return (
    <Dialog
      open={open}
      onClose={onClose}
      aria-labelledby="share-dialog-title"
      aria-describedby="share-dialog-description"
      PaperProps={{
        sx: {
          width: '350px', // 这里设置对话框的宽度
          maxWidth: '90%', // 最大宽度限制，适配小屏幕（可选）
        },
      }}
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
                error={sharePassword.length > 0 && !isValidPassword(sharePassword)}
                sx={{ mt: 2 }}
              />
            )}
          </Box>
        )}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} color="primary">
          取消
        </Button>
        <Button
          onClick={handleConfirm}
          color="primary"
          disabled={!expireTime || (usePassword && !isValidPassword(sharePassword))}
        >
          分享
        </Button>
      </DialogActions>
    </Dialog>
  );
};

export default ShareDialog; 