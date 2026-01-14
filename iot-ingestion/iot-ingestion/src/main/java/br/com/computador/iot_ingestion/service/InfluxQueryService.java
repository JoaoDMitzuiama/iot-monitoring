package br.com.computador.iot_ingestion.service;

import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.QueryApi;
import com.influxdb.query.FluxRecord;
import com.influxdb.query.FluxTable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Slf4j
@Service
public class InfluxQueryService {

    private final InfluxDBClient influxDBClient;
    private final String bucket;
    private final String organization;

    @Autowired
    public InfluxQueryService(
            InfluxDBClient influxDBClient,
            @Value("${influx.bucket}") String bucket,
            @Value("${influx.org}") String organization) {
        this.influxDBClient = influxDBClient;
        this.bucket = bucket;
        this.organization = organization;
    }

    /**
     * Lista todos os dispositivos únicos que enviaram métricas
     */
    public List<String> getActiveDevices() {
        String flux = String.format("""
            from(bucket: "%s")
              |> range(start: -24h)
              |> filter(fn: (r) => r._measurement == "maquina_metrics")
              |> keep(columns: ["deviceId"])
              |> distinct(column: "deviceId")
            """, bucket);

        QueryApi queryApi = influxDBClient.getQueryApi();
        List<FluxTable> tables = queryApi.query(flux, organization);
        
        Set<String> devices = new HashSet<>();
        for (FluxTable table : tables) {
            for (FluxRecord record : table.getRecords()) {
                Object deviceId = record.getValueByKey("deviceId");
                if (deviceId != null) {
                    devices.add(deviceId.toString());
                }
            }
        }
        return new ArrayList<>(devices);
    }

    /**
     * Obtém as métricas mais recentes de um dispositivo
     */
    public Map<String, Object> getLatestMetrics(String deviceId) {
        String flux = String.format("""
            from(bucket: "%s")
              |> range(start: -5m)
              |> filter(fn: (r) => r._measurement == "maquina_metrics")
              |> filter(fn: (r) => r.deviceId == "%s")
              |> last()
            """, bucket, deviceId);

        QueryApi queryApi = influxDBClient.getQueryApi();
        List<FluxTable> tables = queryApi.query(flux, organization);

        Map<String, Object> metrics = new HashMap<>();
        metrics.put("deviceId", deviceId);
        metrics.put("timestamp", Instant.now().toString());

        for (FluxTable table : tables) {
            for (FluxRecord record : table.getRecords()) {
                String field = record.getField();
                Object value = record.getValue();
                if (field != null && value != null) {
                    metrics.put(field, value);
                }
                // Pega o timestamp real do registro
                if (record.getTime() != null) {
                    metrics.put("timestamp", record.getTime().toString());
                }
            }
        }
        return metrics;
    }

    /**
     * Obtém histórico de métricas para gráficos
     * @param deviceId ID do dispositivo
     * @param range Intervalo (ex: "1h", "6h", "24h", "7d")
     */
    public List<Map<String, Object>> getMetricsHistory(String deviceId, String range) {
        String flux = String.format("""
            from(bucket: "%s")
              |> range(start: -%s)
              |> filter(fn: (r) => r._measurement == "maquina_metrics")
              |> filter(fn: (r) => r.deviceId == "%s")
              |> pivot(rowKey:["_time"], columnKey: ["_field"], valueColumn: "_value")
              |> sort(columns: ["_time"])
            """, bucket, range, deviceId);

        QueryApi queryApi = influxDBClient.getQueryApi();
        List<FluxTable> tables = queryApi.query(flux, organization);

        List<Map<String, Object>> history = new ArrayList<>();
        for (FluxTable table : tables) {
            for (FluxRecord record : table.getRecords()) {
                Map<String, Object> point = new HashMap<>();
                point.put("timestamp", record.getTime() != null ? record.getTime().toString() : null);
                point.put("cpu_usage", record.getValueByKey("cpu_usage"));
                point.put("ram_usage", record.getValueByKey("ram_usage"));
                point.put("gpu_temp", record.getValueByKey("gpu_temp"));
                history.add(point);
            }
        }
        return history;
    }
}
