# NeuKnows - Campus AI Intelligent Knowledge Base System (Full-Stack Project)

[![Java](https://img.shields.io/badge/Java-17-blue.svg)](https://www.java.com/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Vue.js](https://img.shields.io/badge/Vue.js-3-green.svg)](https://vuejs.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A full-stack campus intelligent Q&A platform based on **Retrieval-Augmented Generation (RAG)** technology, aimed at providing accurate and intelligent information services for teachers and students. The project adopts a **decoupled frontend and backend** architecture.

*   📁 **[backend](./backend):** Backend services based on Spring Boot and Spring AI.
*   📁 **[frontend](./frontend):** Frontend application based on Vue.js 3 / React.

---

### 🚀 System Architecture Diagram

(*It is strongly recommended to place a comprehensive architecture diagram here showing the interaction between frontend and backend, databases, AI models, and vector stores.*)

![System Architecture Diagram](link_to_your_architecture_image.png)

---

### ✨ Project Highlights

*   **End-to-End RAG Architecture:** Implements a full-link AI core, from multi-format document parsing and asynchronous vectorization to advanced retrieval (HyDE + Reranker) and LLM generation.
*   **Decoupled Frontend/Backend Design:** Clear separation of responsibilities interacting via RESTful APIs, making it easy to develop, deploy, and maintain independently.
*   **Dynamic Model Switching:** The backend employs the Factory and Adapter patterns, supporting dynamic switching between models such as OpenAI and Gemini, ensuring high extensibility.
*   **Comprehensive Security Strategy:** Implements stateless authentication and fine-grained permission control based on Spring Security + JWT, with AES encryption for sensitive data.
*   **Multi-tenant Data Isolation:** Achieves strict isolation between the public knowledge base and individual user knowledge bases via metadata filtering at the vector database level.

---

### 🛠️ Tech Stack Overview

| Category | Backend | Frontend |
| :--- | :--- | :--- |
| **Framework** | Spring Boot, Spring AI, Spring Security | Vue.js 3, Vite, Element Plus |
| **Language** | Java 17 | TypeScript, JavaScript |
| **Database** | MySQL, Redis, ChromaDB | - |
| **Core Dependencies**| JPA/Hibernate, JWT, Apache Tika | Axios, Pinia/Vuex |

---

### 🏃‍ Quick Start

This project contains independent backend and frontend services, which need to be started separately.

#### 1. Start Backend Service

> For detailed instructions, please refer to [backend/README.md](./backend/README.md).

```bash
# Enter the backend directory
cd backend

# (Complete configuration according to backend README instructions)

# Start the service
mvn spring-boot:run
```
The backend service will run at `http://localhost:8080`.

#### 2. Start Frontend Application

> For detailed instructions, please refer to [frontend/README.md](./frontend/README.md).

```bash
# Enter the frontend directory
cd frontend

# Install dependencies
npm install

# (Complete configuration according to frontend README instructions)

# Start development server
npm run dev```
The frontend application will run at `http://localhost:5173` (or your configured port).

---

### 📖 API Documentation

After starting the backend service, visit [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) to view and test the APIs.

---

### 📜 License

This project is licensed under the [MIT License](LICENSE).
