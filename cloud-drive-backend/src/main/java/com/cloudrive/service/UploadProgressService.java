package com.cloudrive.service;

import lombok.Data;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 上传进度跟踪服务
 * 使用内存缓存存储上传进度，前端通过轮询获取进度
 */
@Service
public class UploadProgressService {
    
    // 存储上传任务的进度信息
    private final Map<String, UploadTask> uploadTasks = new ConcurrentHashMap<>();

    /**
     * 创建一个新的上传任务
     * @param taskId 任务ID
     * @param filename 文件名
     * @param totalSize 文件总大小
     * @return 任务ID
     */
    public String createUploadTask(String taskId, String filename, long totalSize) {
        UploadTask task = new UploadTask(taskId, filename, totalSize);
        uploadTasks.put(taskId, task);
        return taskId;
    }

    /**
     * 更新上传进度
     * @param taskId 任务ID
     * @param bytesTransferred 已传输字节数
     * @param totalBytes 总字节数
     */
    public void updateProgress(String taskId, long bytesTransferred, long totalBytes) {
        UploadTask task = uploadTasks.get(taskId);
        if (task != null) {
            task.setBytesTransferred(bytesTransferred);
            task.setTotalSize(totalBytes);
            
            // 计算百分比进度
            if (totalBytes > 0) {
                double percentage = (double) bytesTransferred / totalBytes * 100;
                task.setProgress(Math.min(100, percentage));
            }
        }
    }
    
    /**
     * 累加已传输的字节数
     * @param taskId 任务ID
     * @param additionalBytes 本次传输的字节数
     */
    public void updateBytesTransferred(String taskId, long additionalBytes) {
        UploadTask task = uploadTasks.get(taskId);
        if (task != null) {
            // 累加已传输字节数
            long newBytesTransferred = task.getBytesTransferred() + additionalBytes;
            task.setBytesTransferred(newBytesTransferred);
            
            // 计算百分比进度
            if (task.getTotalSize() > 0) {
                double percentage = (double) newBytesTransferred / task.getTotalSize() * 100;
                task.setProgress(Math.min(100, percentage));
            }
        }
    }

    /**
     * 完成上传任务
     * @param taskId 任务ID
     * @param success 是否成功
     * @param message 消息
     */
    public void completeUploadTask(String taskId, boolean success, String message) {
        UploadTask task = uploadTasks.get(taskId);
        if (task != null) {
            task.setCompleted(true);
            task.setSuccess(success);
            task.setMessage(message);
            task.setProgress(100);
            
            // 使用守护线程在5分钟后移除任务，避免在新线程中访问Sa-Token上下文
            Thread cleanupThread = new Thread(() -> {
                try {
                    Thread.sleep(5 * 60 * 1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                uploadTasks.remove(taskId);
            });
            cleanupThread.setDaemon(true);
            cleanupThread.start();
        }
    }

    /**
     * 获取上传任务
     * @param taskId 任务ID
     * @return 上传任务
     */
    public UploadTask getUploadTask(String taskId) {
        return uploadTasks.get(taskId);
    }

    /**
     * 上传任务
     */
    @Data
    public static class UploadTask {
        private final String id;
        private final String filename;
        private long totalSize;
        private long bytesTransferred;
        private double progress;
        private boolean completed;
        private boolean success;
        private String message;
        private final long createdAt;
    }
}
