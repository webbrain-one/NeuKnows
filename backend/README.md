# NeuKnows 校园AI智能知识库系统

[![Java](https://img.shields.io/badge/Java-17-blue.svg)](https://www.java.com/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.0--M1-orange.svg)](https://spring.io/projects/spring-ai)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

一个基于**检索增强生成 (RAG)** 技术的校园智能问答平台，旨在整合校园公开信息与学生的个人资料，为师生提供精准、智能化的信息服务。

---

### 🚀 技术架构图

(*这里强烈建议你用 draw.io 或 Excalidraw 画一个简单的架构图，然后截图放在这里，会非常加分！*)

![技术架构图](link_to_your_architecture_image.png)

---

### ✨ 核心功能

*   **智能问答:** 基于RAG架构，提供精准的校园信息问答。
*   **多知识库支持:** 隔离公共知识库与个人知识库（如成绩单），保障数据隐私。
*   **多角色系统:** 支持管理员、教师、学生等不同角色，并提供细粒度权限控制。
*   **AI特色应用:**
    *   **学生端:** 拍照搜题、简历分析、教务问答。
    *   **教师端:** 智能生成试题、教学大纲。
*   **后台管理:** 提供用户管理、知识库文档管理、系统状态监控等功能。

---

### 🛠️ 技术栈

| 分类 | 技术 |
| :--- | :--- |
| **核心框架** | Spring Boot, Spring MVC, Spring Security |
| **AI 引擎** | Spring AI, LangChain4j, RAG, HyDE, Reranker |
| **模型集成** | OpenAI (GPT-4o), Google Gemini |
| **数据库** | MySQL, JPA/Hibernate, **ChromaDB (向量库)** |
| **缓存** | Redis |
| **认证授权** | JWT |
| **工具库** | Lombok, Apache Tika, POI, Jsoup |

---

### 🏃‍ 快速开始

1.  **环境准备**
    *   JDK 17
    *   Maven 3.8+
    *   MySQL 8.0
    *   Redis
    *   Docker (用于运行 ChromaDB)

2.  **运行 ChromaDB**
    ```bash
    docker run -p 8000:8000 chromadb/chroma
    ```

3.  **配置**
    *   创建MySQL数据库 `neu_knows_db`。
    *   将 `application.properties.example` 复制为 `application.properties`。
    *   在 `application.properties` 中填入你自己的数据库密码、API Key等信息。

4.  **启动**
    ```bash
    mvn spring-boot:run
    ```

---

### 📖 API 文档

项目启动后，访问 [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) 查看和测试API。

---

### 📜 开源协议

本项目采用 [MIT License](LICENSE) 开源协议。