# Java Socket Communication PoC

這是一個基於 Java 與 Spring Boot 的 Socket 通訊概念驗證（PoC）專案。展示了在 Google Cloud Platform (GCP) 環境下，如何實現 GKE (Google Kubernetes Engine) 上的 Client 與 GCE (Google Compute Engine) 上的 Server 進行多埠位 Socket 連線。

## 專案目標
- 驗證跨雲端服務（GKE to GCE）的內部網路 Socket 連線。
- 模擬多個 Client 同時連線至 Server 指定的埠位範圍 (10050-10060)。
- 實現結構化的 JSON 日誌輸出，便於後續監控與分析。

## 技術棧
- **Language:** Java 17
- **Framework:** Spring Boot 3.2.3
- **Infrastructure:** Google Cloud (GCE, GKE, Artifact Registry)
- **Containerization:** Docker & Kubernetes

---

## 系統架構

以下圖表說明了 Client (GKE) 與 Server (GCE) 之間的互動流程：

```mermaid
sequenceDiagram
    participant C as Client (GKE Pod)
    participant S as Server (GCE VM)

    Note over S: Server 啟動並監聽埠位 10050-10060
    
    rect rgb(240, 240, 240)
        Note right of C: Client 隨機選擇 20050-20060 作為本地埠位
        C->>S: 發起連線 (目標：SERVER_HOST:隨機埠位 10050-10060)
        S-->>C: 接受連線 (TCP Handshake)
    end

    C->>S: 傳送資料/維持連線
    S->>S: 記錄 CLIENT_CONNECTED (JSON Log)
    
    Note over C,S: 持續通訊...
    
    S->>S: 定期輸出 STATUS_REPORT (Active Connections)
```

---

## 專案結構

```text
.
├── Dockerfile              # 用於構建 Client 端的 Docker 映像檔
├── k8s-deployment.yaml     # GKE 部署設定 (Client)
├── setup_gce.sh           # GCE 基礎設施自動化設定腳本 (Server)
├── pom.xml                # Maven 依賴管理
├── .env-sample            # 環境變數範本
└── src/main/java/...
    ├── ClientComponent.java # Client 端邏輯 (Spring Profile: client)
    ├── ServerComponent.java # Server 端邏輯 (Spring Profile: server)
    └── PocApplication.java  # 程式入口
```

---

## 快速上手

### 1. 環境準備
複製 `.env-sample` 並重新命名為 `.env`，填入您的 GCP 相關資訊：
```bash
cp .env-sample .env
# 編輯 .env 填入實際的 Project ID, Region, Server IP 等
```

### 2. 部署 Server (GCE)
執行自動化腳本來建立 GCE 執行體與防火牆規則：
```bash
chmod +x setup_gce.sh
./setup_gce.sh
```
*腳本執行完成後，請記下 GCE 的內部 IP 並更新至 `.env` 的 `SERVER_HOST`。*

### 3. 啟動 Server 程式
在 GCE 執行體內，編譯並啟動程式（使用 `server` profile）：
```bash
mvn clean package
java -Dspring.profiles.active=server -jar target/socket-poc-0.0.1-SNAPSHOT.jar
```

### 4. 部署 Client (GKE)
將 Client 映像檔推送到 Artifact Registry，並部署至 GKE：
```bash
# 注入環境變數並部署
export $(grep -v '^#' .env | xargs)
envsubst < k8s-deployment.yaml | kubectl apply -f -
```

---

## 日誌格式 (JSON)
系統會輸出結構化的日誌，範例如下：
```json
{
  "timestamp": "2026-04-05T10:00:00.000Z",
  "event_type": "CLIENT_CONNECTED",
  "server_ip": "localhost",
  "client_ip": "10.x.x.x",
  "client_source_port": 20055,
  "message": "Client connected"
}
```

## 安全性提醒
- **`.env` 檔案已被加入 `.gitignore`**，請確保不要將包含真實金鑰或 IP 的檔案上傳至公開倉庫。
- 專案中使用 `envsubst` 處理 Kubernetes 部署檔，請確保您的環境已安裝該工具。
