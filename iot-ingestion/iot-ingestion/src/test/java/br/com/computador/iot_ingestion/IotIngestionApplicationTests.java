package br.com.computador.iot_ingestion;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"mqtt.broker.url=tcp://localhost:1883",
		"mqtt.client.id=test-ingestor",
		"mqtt.topic=maquinas/+/telemetria",
		"mqtt.auto-startup=false",
		"influx.url=http://localhost:8086",
		"influx.token=test-token",
		"influx.org=test-org",
		"influx.bucket=test-bucket"
})
class IotIngestionApplicationTests {

	@Test
	void contextLoads() {
	}

}
