# Cloud Drive 云盘系统

Cloud Drive 是一个现代化的云存储系统，提供文件上传、下载、分享等功能，支持用户注册登录、文件管理、分享链接等特性。系统采用前后端分离架构，提供安全、可靠、高性能的文件存储服务。

## 技术栈

### 后端技术栈
- **核心框架**：Spring Boot 3.2.3
- **安全认证**：Sa-Token 1.42.0
- **数据存储**：
  - MySQL：关系型数据库
  - Redis：缓存、分布式锁、限流
  - 阿里云 OSS：对象存储服务
- **其他技术**：
  - Redisson：Redis 客户端，提供分布式锁等功能
  - ShedLock：分布式任务调度锁
  - MapStruct：对象映射工具
  - Lombok：简化代码
  - JPA：数据访问层
  - Elasticsearch：搜索引擎（可选）

### 前端技术栈
- **核心框架**：React 19
- **构建工具**：Vite 6
- **UI 框架**：
  - Material-UI (MUI) 7
  - Flowbite React
- **其他技术**：
  - TypeScript
  - React Router DOM 7
  - FilePond：文件上传组件
  - Emotion：CSS-in-JS 解决方案

## 功能特性

- 用户管理
  - 邮箱注册
  - 验证码登录
  - 用户认证
- 文件管理
  - 文件上传/下载
  - 文件分享
  - 文件预览
  - 上传进度跟踪
- 安全特性
  - 接口限流
  - 分布式锁
  - 文件访问控制
  - 分享链接加密

## 本地开发环境搭建

### 环境要求
- JDK 17+
- Node.js 18+
- MySQL 8.0+
- Redis 6.0+
- Maven 3.6+

### 后端启动步骤

1. 配置数据库
   ```sql
   CREATE DATABASE cloud_drive CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

2. 配置 Redis
   - 确保 Redis 服务已启动
   - 默认端口：6379

3. 配置阿里云 OSS（可选）
   - 在 `application.yml` 中配置 OSS 相关参数
   - 如果不需要 OSS，可以禁用相关功能

4. 启动后端服务
   ```bash
   cd cloud-drive-backend
   mvn spring-boot:run
   ```

### 前端启动步骤

1. 安装依赖
   ```bash
   cd cloud-drive-web
   npm install
   ```

2. 启动开发服务器
   ```bash
   npm run dev
   ```

3. 构建生产版本
   ```bash
   npm run build
   ```

## 项目结构

```
cloud-drive/
├── cloud-drive-backend/        # 后端项目
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/cloudrive/
│   │   │   │       ├── config/        # 配置类
│   │   │   │       ├── controller/    # 控制器
│   │   │   │       ├── service/       # 服务层
│   │   │   │       ├── repository/    # 数据访问层
│   │   │   │       ├── model/         # 数据模型
│   │   │   │       ├── common/        # 公共组件
│   │   │   │       └── redis/         # Redis 操作类
│   │   │   └── resources/     # 配置文件
│   │   └── test/              # 测试代码
│   └── pom.xml                # Maven 配置
│
└── cloud-drive-web/           # 前端项目
    ├── src/
    │   ├── components/        # React 组件
    │   ├── pages/            # 页面组件
    │   ├── services/         # API 服务
    │   ├── utils/            # 工具函数
    │   └── App.tsx           # 应用入口
    ├── package.json          # 依赖配置
    └── vite.config.ts        # Vite 配置
```

## 注意事项

1. 首次运行前请确保已正确配置数据库和 Redis
2. 生产环境部署时请修改相关安全配置
3. 文件上传大小限制可在配置文件中调整
4. 建议在生产环境中使用 HTTPS
5. 请妥善保管阿里云 OSS 的访问密钥

## 许可证

[MIT License](LICENSE)
