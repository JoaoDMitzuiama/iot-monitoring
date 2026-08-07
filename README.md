# IoT Monitoring System

Projeto de monitoramento de máquinas em tempo real. A ideia é executar um agente
leve em cada computador, enviar as métricas por MQTT e visualizar o estado das
máquinas em um dashboard web.

O projeto foi criado para praticar uma arquitetura distribuída parecida com as
utilizadas em cenários de IoT e monitoramento industrial. Ele separa a coleta, o
processamento e a visualização dos dados em componentes independentes.

## Arquitetura

```text
┌─────────────────┐     MQTT      ┌─────────────────┐     Query      ┌─────────────────┐
│   iot-agent     │ ───────────►  │  iot-ingestion  │ ─────────────►│   InfluxDB      │
│   (Go)          │               │  (Spring Boot)  │               │                 │
└─────────────────┘               └─────────────────┘               └─────────────────┘
                                          │
                                          │ REST API
                                          ▼
                                  ┌─────────────────┐
                                  │  iot-dashboard  │
                                  │  (React)        │
                                  └─────────────────┘
```

## Componentes

### `iot-agent`

Agente escrito em Go que coleta métricas da máquina a cada 5 segundos:

- uso de CPU, memória e disco;
- tráfego de rede e endereço IP;
- uso e temperatura de GPU NVIDIA, quando disponível;
- cinco processos com maior consumo de memória.

Os dados são publicados em um broker MQTT.

### `iot-ingestion`

Backend em Spring Boot responsável por:

- consumir as mensagens recebidas via MQTT;
- persistir as métricas no InfluxDB;
- disponibilizar uma API REST para consulta dos dados.

### `iot-dashboard`

Interface em React para acompanhar as métricas. O dashboard exibe cards e
gráficos atualizados periodicamente para facilitar a leitura do estado de cada
máquina.

## Tecnologias

- Go
- Java e Spring Boot
- MQTT e Eclipse Mosquitto
- InfluxDB
- React, Vite e Chart.js
- Docker

## Como executar

### Pré-requisitos

- Docker
- Go 1.21 ou superior
- Java 17 ou superior
- Node.js 18 ou superior

### 1. Infraestrutura

Inicie o broker MQTT e o InfluxDB:

```bash
docker run -d --name mosquitto -p 1883:1883 eclipse-mosquitto
docker run -d --name influxdb -p 8086:8086 influxdb:2.0
```

### 2. Backend

```bash
cd iot-ingestion/iot-ingestion
cp src/main/resources/application.properties.example src/main/resources/application.properties
./mvnw spring-boot:run
```

Antes de iniciar o backend, configure o acesso ao InfluxDB no arquivo
`application.properties`.

### 3. Agente

```bash
cd iot-agent
go run main.go
```

### 4. Dashboard

```bash
cd iot-dashboard
npm install
npm run dev
```

O dashboard ficará disponível em `http://localhost:3000`.

## Cuidados com credenciais

O arquivo `application.properties` não deve ser versionado quando contiver
tokens reais. Use o arquivo `.example` como ponto de partida e mantenha
credenciais fora do repositório.
