package main

import (
	"bytes"
	"encoding/json"
	"fmt"
	"log"
	"os"
	"os/exec"
	"sort"
	"strconv"
	"strings"
	"time"

	stdNet "net" // Alias para não conflitar

	mqtt "github.com/eclipse/paho.mqtt.golang" // Lib MQTT
	"github.com/shirou/gopsutil/v3/cpu"
	"github.com/shirou/gopsutil/v3/disk"
	"github.com/shirou/gopsutil/v3/mem"
	"github.com/shirou/gopsutil/v3/net"
	"github.com/shirou/gopsutil/v3/process"
)

// --- Estruturas (Mesmas da versão anterior) ---
type ProcessInfo struct {
	PID       int32   `json:"pid"`
	Name      string  `json:"name"`
	MemUsage  float64 `json:"mem_usage_percent"`
	MemUsedMB uint64  `json:"mem_used_mb"`
}

type NetworkStats struct {
	BytesSent uint64 `json:"bytes_sent"`
	BytesRecv uint64 `json:"bytes_recv"`
	IP        string `json:"ip_address"`
}

type GPUStats struct {
	Name        string  `json:"name"`
	Usage       float64 `json:"usage_percent"`
	MemUsedMB   uint64  `json:"mem_used_mb"`
	Temperature float64 `json:"temperature_c"`
}

type TelemetryData struct {
	DeviceID     string        `json:"deviceId"`
	Timestamp    int64         `json:"timestamp"`
	CPUUsage     float64       `json:"cpu_usage_percent"`
	MemUsage     float64       `json:"mem_usage_percent"`
	DiskUsage    float64       `json:"disk_usage_percent"`
	Network      NetworkStats  `json:"network"`
	GPU          *GPUStats     `json:"gpu,omitempty"`
	TopProcesses []ProcessInfo `json:"top_processes"`
}

const (
	BrokerURL = "tcp://localhost:1883"
	Topic     = "maquinas/%s/telemetria"
)

func main() {
	interval := 5 * time.Second
	deviceID, _ := os.Hostname()

	// 1. Conexão MQTT
	client := connectMQTT(deviceID)
	defer client.Disconnect(250)

	fmt.Printf("Agente IoT Online em: %s\n", deviceID)
	fmt.Printf("Enviando dados para %s a cada %s...\n", BrokerURL, interval)

	ticker := time.NewTicker(interval)
	defer ticker.Stop()

	for range ticker.C {
		// 2. Coleta
		metrics, err := collectMetrics(deviceID)
		if err != nil {
			log.Printf("Erro na coleta: %v", err)
			continue
		}

		// 3. Serialização
		payload, _ := json.Marshal(metrics)

		// 4. Publicação (Fire and Forget)
		topicDinamic := fmt.Sprintf(Topic, deviceID)
		token := client.Publish(topicDinamic, 0, false, payload)
		token.Wait() // Aguarda o envio ser confirmado pelo client local

		if token.Error() != nil {
			log.Printf("FALHA ao enviar: %v", token.Error())
		} else {
			fmt.Printf("[OK] Enviado %d bytes para tópico: %s\n", len(payload), topicDinamic)
		}
	}
}

func connectMQTT(clientID string) mqtt.Client {
	opts := mqtt.NewClientOptions()
	opts.AddBroker(BrokerURL)
	opts.SetClientID(clientID)
	opts.SetKeepAlive(60 * time.Second)
	// Callback se cair a conexão
	opts.SetConnectionLostHandler(func(c mqtt.Client, err error) {
		fmt.Printf("conexão perdida: %v\n", err)
	})

	client := mqtt.NewClient(opts)
	if token := client.Connect(); token.Wait() && token.Error() != nil {
		panic(token.Error()) // Falha crítica se não conectar no boot
	}
	return client
}

func collectMetrics(id string) (TelemetryData, error) {
	// 1. CPU
	cpuPercent, _ := cpu.Percent(time.Second, false)
	cVal := 0.0
	if len(cpuPercent) > 0 {
		cVal = truncate(cpuPercent[0])
	}

	// 2. Memória
	vMem, _ := mem.VirtualMemory()

	// 3. Disco
	diskInfo, _ := disk.Usage("/")

	// 4. Rede
	netInfo := getNetworkInfo()

	// 5. GPU (Nvidia apenas)
	gpuInfo := getNvidiaStats()

	// 6. Top Processos (Por Memória - é mais rápido e estável que CPU)
	topProcs := getTopProcesses()

	return TelemetryData{
		DeviceID:     id,
		Timestamp:    time.Now().Unix(),
		CPUUsage:     cVal,
		MemUsage:     truncate(vMem.UsedPercent),
		DiskUsage:    truncate(diskInfo.UsedPercent),
		Network:      netInfo,
		GPU:          gpuInfo,
		TopProcesses: topProcs,
	}, nil
}

// --- Funções Auxiliares ---

func getNetworkInfo() NetworkStats {
	// Pega contadores de I/O de todas as interfaces combinadas
	ioCounters, err := net.IOCounters(false)
	sent := uint64(0)
	recv := uint64(0)
	if err == nil && len(ioCounters) > 0 {
		sent = ioCounters[0].BytesSent
		recv = ioCounters[0].BytesRecv
	}

	// Tenta pegar o IP outbound preferido (UDP trick)
	// Isso evita iterar todas as interfaces para achar qual tem internet
	ip := "unknown"
	conn, err := stdNet.Dial("udp", "8.8.8.8:80")
	if err == nil {
		localAddr := conn.LocalAddr().(*stdNet.UDPAddr)
		ip = localAddr.IP.String()
		conn.Close()
	}

	return NetworkStats{
		BytesSent: sent,
		BytesRecv: recv,
		IP:        ip,
	}
}

// Necessário alias pois já importamos gopsutil/net

func getTopProcesses() []ProcessInfo {
	procs, err := process.Processes()
	if err != nil {
		return []ProcessInfo{}
	}

	var processList []ProcessInfo

	for _, p := range procs {
		// Ignora erros de permissão (comum no Windows/Linux)
		name, err := p.Name()
		if err != nil {
			continue
		}

		memInfo, err := p.MemoryInfo()
		if err != nil {
			continue
		}

		// Otimização: Ignora processos com 0 memória para não poluir a lista antes do sort
		if memInfo.RSS == 0 {
			continue
		}

		memUsage, _ := p.MemoryPercent()

		processList = append(processList, ProcessInfo{
			PID:       p.Pid,
			Name:      name,
			MemUsedMB: memInfo.RSS / 1024 / 1024,
			MemUsage:  truncate(float64(memUsage)),
		})
	}

	// Ordena por uso de Memória (Decrescente)
	sort.Slice(processList, func(i, j int) bool {
		return processList[i].MemUsedMB > processList[j].MemUsedMB
	})

	// Pega apenas os top 5
	if len(processList) > 5 {
		return processList[:5]
	}
	return processList
}

func getNvidiaStats() *GPUStats {
	// Verifica se nvidia-smi existe rodando o comando
	// Formato CSV: util_gpu, memory_used, temp_gpu, name
	cmd := exec.Command("nvidia-smi", "--query-gpu=utilization.gpu,memory.used,temperature.gpu,name", "--format=csv,noheader,nounits")
	var out bytes.Buffer
	cmd.Stdout = &out
	err := cmd.Run()
	if err != nil {
		// Se der erro, assume que não tem GPU Nvidia
		return nil
	}

	// Exemplo de output: "45, 2048, 65, NVIDIA GeForce RTX 3060"
	output := strings.TrimSpace(out.String())
	parts := strings.Split(output, ",")

	if len(parts) < 4 {
		return nil
	}

	usage, _ := strconv.ParseFloat(strings.TrimSpace(parts[0]), 64)
	memUsed, _ := strconv.ParseUint(strings.TrimSpace(parts[1]), 10, 64)
	temp, _ := strconv.ParseFloat(strings.TrimSpace(parts[2]), 64)
	name := strings.TrimSpace(parts[3])

	return &GPUStats{
		Name:        name,
		Usage:       usage,
		MemUsedMB:   memUsed,
		Temperature: temp,
	}
}

func truncate(val float64) float64 {
	return float64(int(val*100)) / 100
}

func printJSON(data TelemetryData) {
	jsonData, err := json.MarshalIndent(data, "", "  ")
	if err != nil {
		return
	}
	fmt.Println(string(jsonData))
	fmt.Println("---------------------------------------------------")
}
