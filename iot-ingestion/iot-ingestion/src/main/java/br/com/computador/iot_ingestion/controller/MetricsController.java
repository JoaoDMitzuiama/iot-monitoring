package br.com.computador.iot_ingestion.controller;

import br.com.computador.iot_ingestion.service.InfluxQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/metrics")
@RequiredArgsConstructor
@CrossOrigin(origins = "*") // Permite acesso de qualquer origem (rede local)
public class MetricsController {

    private final InfluxQueryService influxQueryService;

    /**
     * Lista todos os dispositivos ativos (que enviaram dados nas últimas 24h)
     * GET /api/metrics/devices
     */
    @GetMapping("/devices")
    public ResponseEntity<List<String>> getDevices() {
        List<String> devices = influxQueryService.getActiveDevices();
        return ResponseEntity.ok(devices);
    }

    /**
     * Obtém as métricas mais recentes de um dispositivo específico
     * GET /api/metrics/latest/{deviceId}
     */
    @GetMapping("/latest/{deviceId}")
    public ResponseEntity<Map<String, Object>> getLatestMetrics(@PathVariable String deviceId) {
        Map<String, Object> metrics = influxQueryService.getLatestMetrics(deviceId);
        return ResponseEntity.ok(metrics);
    }

    /**
     * Obtém histórico de métricas para gráficos
     * GET /api/metrics/history/{deviceId}?range=1h
     * Ranges válidos: 1h, 6h, 24h, 7d
     */
    @GetMapping("/history/{deviceId}")
    public ResponseEntity<List<Map<String, Object>>> getMetricsHistory(
            @PathVariable String deviceId,
            @RequestParam(defaultValue = "1h") String range) {
        
        // Validação básica do range para evitar injection
        if (!range.matches("^[0-9]+[hdm]$")) {
            range = "1h";
        }
        
        List<Map<String, Object>> history = influxQueryService.getMetricsHistory(deviceId, range);
        return ResponseEntity.ok(history);
    }
}
