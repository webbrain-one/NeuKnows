# NeuKnows - 校园AI智能知识库系统 (全栈项目)

[![Java](https://img.shields.io/badge/Java-17-blue.svg)](https://www.java.com/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Vue.js](https://img.shields.io/badge/Vue.js-3-green.svg)](https://vuejs.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

一个基于**检索增强生成 (RAG)** 技术的全栈校园智能问答平台，旨在为师生提供精准、智能化的信息服务。项目采用**前后端分离**架构。

*   📁 **[backend](./backend):** 基于 Spring Boot 和 Spring AI 的后端服务。
*   📁 **[frontend](./frontend):** 基于 Vue.js 3 / React 的前端应用。

---

### 🚀 系统架构图

(*这里依然强烈建议放一张能体现前后端交互、数据库、AI模型、向量库的整体架构图。*)

![系统架构图](link_to_your_architecture_image.png)

---

### ✨ 项目亮点

*   **端到端 RAG 架构:** 实现了从多格式文档解析、异步向量化到高级检索（HyDE + Reranker）和LLM生成的全链路AI核心。
*   **前后端分离设计:** 清晰的职责划分，通过 RESTful API 进行交互，易于独立开发、部署和维护。
*   **动态模型切换:** 后端采用工厂+适配器模式，支持在OpenAI、Gemini等模型间动态切换，具备高扩展性。
*   **全方位安全策略:** 基于 Spring Security + JWT 实现无状态认证与细粒度权限控制，并对敏感数据进行AES加密。
*   **多租户数据隔离:** 在向量数据库层面通过元数据过滤，实现了公共知识库与用户个人知识库的严格隔离。

---

### 🛠️ 技术栈概览

| 类别 | 后端 (Backend) | 前端 (Frontend) |
| :--- | :--- | :--- |
| **框架** | Spring Boot, Spring AI, Spring Security | Vue.js 3, Vite, Element Plus |
| **语言** | Java 17 | TypeScript, JavaScript |
| **数据库** | MySQL, Redis, ChromaDB | - |
| **核心依赖**| JPA/Hibernate, JWT, Apache Tika | Axios, Pinia/Vuex |

---

### 🏃‍ 快速启动

本项目包含独立的后端和前端服务，需要分别启动。

#### 1. 启动后端服务

> 详细说明请参考 [backend/README.md](./backend/README.md)。

```bash
# 进入后端目录
cd backend

# (根据后端README指引完成配置)

# 启动服务
mvn spring-boot:run
```
后端服务将运行在 `http://localhost:8080`。

#### 2. 启动前端应用

> 详细说明请参考 [frontend/README.md](./frontend/README.md)。

```bash
# 进入前端目录
cd frontend

# 安装依赖
npm install

# (根据前端README指引完成配置)

# 启动开发服务器
npm run dev```
前端应用将运行在 `http://localhost:5173` (或你的配置端口)。

---

### 📖 API 文档

后端服务启动后，访问 [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) 查看和测试API。

---

### 📜 开源协议

本项目采用 [MIT License](LICENSE) 开源协议。