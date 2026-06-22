package br.com.computador.iot_ingestion.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.WriteApiBlocking;
import com.influxdb.client.domain.WritePrecision;
import com.influxdb.client.write.Point;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.core.MessageProducer;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.support.DefaultPahoMessageConverter;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;

import java.time.Instant;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class MqttIngestionFlow {

    private final InfluxDBClient influxDBClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${mqtt.broker.url}")
    private String brokerUrl;

    @Value("${mqtt.topic}")
    private String topic;

    @Value("${mqtt.client.id}")
    private String clientId;

    @Value("${mqtt.auto-startup:true}")
    private boolean autoStartup;

    // 1. Canal de entrada
    @Bean
    public MessageChannel mqttInputChannel() {
        return new DirectChannel();
    }

    // 2. Adaptador MQTT -> Canal
    @Bean
    public MessageProducer inbound() {
        MqttPahoMessageDrivenChannelAdapter adapter =
                new MqttPahoMessageDrivenChannelAdapter(brokerUrl, clientId, topic);
        adapter.setCompletionTimeout(5000);
        adapter.setConverter(new DefaultPahoMessageConverter());
        adapter.setQos(1);
        adapter.setAutoStartup(autoStartup);
        adapter.setOutputChannel(mqttInputChannel());
        return adapter;
    }

    // 3. Processador da Mensagem
    @Bean
    @ServiceActivator(inputChannel = "mqttInputChannel")
    public MessageHandler handler() {
        return message -> {
            String payload = (String) message.getPayload();
            try {
                // Parse do JSON
                JsonNode json = objectMapper.readTree(payload);
                String deviceId = json.get("deviceId").asText();

                // Extração segura dos dados
                double cpu = json.has("cpu_usage_percent") ? json.get("cpu_usage_percent").asDouble() : 0.0;
                double ram = json.has("mem_usage_percent") ? json.get("mem_usage_percent").asDouble() : 0.0;
                double gpuTemp = 0.0;

                // Tratamento para GPU (pode ser null ou inexistente)
                if (json.has("gpu") && !json.get("gpu").isNull()) {
                    JsonNode gpuNode = json.get("gpu");
                    if (gpuNode.has("temperature_c")) {
                        gpuTemp = gpuNode.get("temperature_c").asDouble();
                    }
                }

                // Montagem do Ponto para o InfluxDB
                Point point = Point.measurement("maquina_metrics")
                        .addTag("deviceId", deviceId)
                        .addField("cpu_usage", cpu)
                        .addField("ram_usage", ram)
                        .addField("gpu_temp", gpuTemp)
                        .time(Instant.now(), WritePrecision.MS);

                // Escrita
                WriteApiBlocking writeApi = influxDBClient.getWriteApiBlocking();
                writeApi.writePoint(point);

                log.info("Persistido: {} -> CPU: {}% | RAM: {}%", deviceId, cpu, ram);

            } catch (Exception e) {
                log.error("Erro no parse/gravacao: {} | Payload: {}", e.getMessage(), payload);
            }
        };
    }
}
