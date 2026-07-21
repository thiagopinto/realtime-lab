package io.github.thiagopinto.realtimelab.metrics;

import java.time.Instant;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface SystemMetricRepository extends MongoRepository<SystemMetric, String> {
	
	// Para o Polling: Busca apenas os dados que chegaram APÓS o último timestamp conhecido pelo cliente
	List<SystemMetric> findByTimestampGreaterThanOrderByTimestampAsc(Instant timestamp);
	
	// Para o carregamento inicial da tela (últimos 30 pontos do gráfico)
	List<SystemMetric> findTop30ByOrderByTimestampDesc();
}
