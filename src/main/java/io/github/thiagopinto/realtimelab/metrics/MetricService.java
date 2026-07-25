package io.github.thiagopinto.realtimelab.metrics;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.async.DeferredResult;

@Service
public class MetricService {

	private static final Logger logger = LoggerFactory.getLogger(MetricService.class);
	private final SystemMetricRepository metricRepository;

	// Lista thread-safe de requisições HTTP Long Polling aguardando novos dados
	private final List<DeferredResult<List<SystemMetric>>> activeLongPolls = Collections
			.synchronizedList(new ArrayList<>());

	public MetricService(SystemMetricRepository metricRepository) {
		this.metricRepository = metricRepository;
	}

	// --- 1. SALVAR DADO E LIBERAR O LONG POLLING ---
	public SystemMetric saveMetric(SystemMetric metric) {
		metric.setId(null); // Garante que o ID seja nulo para que o MongoDB gere um novo
		metric.setTimestamp(Instant.now()); // Define o timestamp atual

		// Salva o dado no banco de dados
		SystemMetric savedMetric = metricRepository.save(metric);
		logger.info("Saved new metric: {} with value: {} at timestamp: {}", savedMetric.getName(),
				savedMetric.getValue(), savedMetric.getTimestamp());

		// Notifica todos os clientes que estão aguardando novos dados via Long Polling
		synchronized (activeLongPolls) {
			List<DeferredResult<List<SystemMetric>>> copy = new ArrayList<>(activeLongPolls);
			activeLongPolls.clear();
			for (DeferredResult<List<SystemMetric>> activeLongPoll : copy) {
				activeLongPoll.setResult(List.of(savedMetric));
			}
		}

		return savedMetric;
	}

	// --- 2. SHORT POLLING (Consulta rápida e imediata) ---
	public List<SystemMetric> getMetricsSince(Instant timestamp) {
		if (timestamp == null) {
			return metricRepository.findTop30ByOrderByTimestampDesc();
		}
		return metricRepository.findByTimestampGreaterThanOrderByTimestampAsc(timestamp);
	}

	// --- 3. LONG POLLING (Aguarda até 10 segundos se não houver dado novo) ---
	public DeferredResult<List<SystemMetric>> getMetricsLongPolling(Instant timestamp) {
		DeferredResult<List<SystemMetric>> deferredResult = new DeferredResult<>(10000L, Collections.emptyList()); // 10
																													// segundos

		// Primeiro, verificamos se JÁ EXISTE algum dado novo no banco desde o último
		// pedido
		List<SystemMetric> recentMetrics = getMetricsSince(timestamp);

		if (!recentMetrics.isEmpty()) {
			deferredResult.setResult(recentMetrics);
			return deferredResult;
		}
		
		// Se não tem dado novo, "penduramos" a requisição na nossa lista de espera
        activeLongPolls.add(deferredResult);
        logger.debug("Cliente entrou em espera no Long Polling. Total aguardando: {}", activeLongPolls.size());

        // Callbacks para limpar a memória se o navegador fechar ou der timeout
        deferredResult.onCompletion(() -> activeLongPolls.remove(deferredResult));
        deferredResult.onTimeout(() -> activeLongPolls.remove(deferredResult));

		return deferredResult;
	}

}
