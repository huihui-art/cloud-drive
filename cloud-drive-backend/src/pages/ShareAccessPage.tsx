import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import Cookies from 'js-cookie';
import axios from 'axios';
import { message } from 'antd';
import { ShareFileVO } from '../types/ShareFileVO';

const ShareAccessPage: React.FC = () => {
    const { shareCode } = useParams<{ shareCode: string }>();
    const [password, setPassword] = useState('');
    const [showPasswordInput, setShowPasswordInput] = useState(false);
    const [shareInfo, setShareInfo] = useState<ShareFileVO | null>(null);
    const navigate = useNavigate();

    // 获取特定分享的token
    const getShareToken = (code: string) => {
        return Cookies.get(`share_token_${code}`);
    };

    // 保存特定分享的token
    const saveShareToken = (code: string, token: string) => {
        Cookies.set(`share_token_${code}`, token, { expires: 1 }); // 1天过期
    };

    // 清除特定分享的token
    const clearShareToken = (code: string) => {
        Cookies.remove(`share_token_${code}`);
    };

    // 使用token访问分享
    const accessWithToken = async (code: string, token: string) => {
        try {
            const response = await axios.get(`/api/share/access/${code}`, {
                headers: {
                    'X-Share-Token': token
                }
            });
            setShareInfo(response.data.data);
            setShowPasswordInput(false);
        } catch (error) {
            // token无效，清除cookie并显示密码输入框
            clearShareToken(code);
            setShowPasswordInput(true);
        }
    };

    // 使用密码访问分享
    const accessWithPassword = async () => {
        try {
            const response = await axios.post(`/api/share/access/${shareCode}`, { password });
            const { token } = response.data.data;
            saveShareToken(shareCode!, token);
            setShareInfo(response.data.data);
            setShowPasswordInput(false);
        } catch (error) {
            message.error('密码错误');
        }
    };

    useEffect(() => {
        const fetchShareInfo = async () => {
            try {
                const response = await axios.get(`/api/share/info/${shareCode}`);
                const info = response.data.data;
                setShareInfo(info);

                if (info.hasPassword) {
                    const token = getShareToken(shareCode!);
                    if (token) {
                        await accessWithToken(shareCode!, token);
                    } else {
                        setShowPasswordInput(true);
                    }
                }
            } catch (error) {
                message.error('获取分享信息失败');
            }
        };

        if (shareCode) {
            fetchShareInfo();
        }
    }, [shareCode]);

    // ... rest of the component code ...
};

export default ShareAccessPage; 