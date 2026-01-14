# IoT Monitoring System

Sistema de monitoramento de máquinas em tempo real com coleta de métricas (CPU, RAM, GPU, Rede) e visualização via dashboard.

## 🏗️ Arquitetura

```
┌─────────────────┐     MQTT      ┌─────────────────┐     Query      ┌─────────────────┐
│   iot-agent     │ ───────────►  │  iot-ingestion  │ ───────────────│   InfluxDB      │
│   (Go)          │               │  (Spring Boot)  │                │                 │
└─────────────────┘               └─────────────────┘                └─────────────────┘
                                          │
                                          │ REST API
                                          ▼
                                  ┌─────────────────┐
                                  │  iot-dashboard  │
                                  │  (React)        │
                                  └─────────────────┘
```

## 📦 Componentes

### iot-agent (Go)
Agente que roda nas máquinas a serem monitoradas. Coleta métricas a cada 5 segundos:
- CPU, Memória, Disco
- Rede (bytes enviados/recebidos, IP)
- GPU NVIDIA (uso, temperatura)
- Top 5 processos por memória

### iot-ingestion (Spring Boot)
Backend que:
- Recebe dados via MQTT
- Persiste no InfluxDB
- Expõe API REST para o dashboard

### iot-dashboard (React + Vite)
Frontend com:
- Gráficos em tempo real (Chart.js)
- Cards de métricas
- Design dark mode moderno

## 🚀 Como Executar

### Pré-requisitos
- Docker (para Mosquitto e InfluxDB)
- Go 1.21+
- Java 17+
- Node.js 18+

### 1. Infraestrutura (Docker)
```bash
# Mosquitto MQTT Broker
docker run -d --name mosquitto -p 1883:1883 eclipse-mosquitto

# InfluxDB
docker run -d --name influxdb -p 8086:8086 influxdb:2.0
```

### 2. Backend (Spring Boot)
```bash
cd iot-ingestion/iot-ingestion

# Copie e configure o arquivo de properties
cp src/main/resources/application.properties.example src/main/resources/application.properties
# Edite application.properties com seu token do InfluxDB

# Execute
./mvnw spring-boot:run
```

### 3. Agente (Go)
```bash
cd iot-agent
go run main.go
```

### 4. Dashboard (React)
```bash
cd iot-dashboard
npm install
npm run dev
# Acesse http://localhost:3000
```

## 🔒 Segurança

- **Nunca commite** o arquivo `application.properties` com tokens reais
- Use o arquivo `.example` como template
- Para produção, use variáveis de ambiente

## 📄 Licença

MIT
