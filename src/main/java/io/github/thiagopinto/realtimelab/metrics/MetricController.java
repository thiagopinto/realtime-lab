package io.github.thiagopinto.realtimelab.metrics;

import java.time.Instant;
import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;

@RestController
@RequestMapping("/api/metrics")
public class MetricController {
	
	private final MetricService metricService;
	
	public MetricController(MetricService metricService) {
		this.metricService = metricService;
	}
	
	
	// 1. SHORT POLLING: O frontend chama isso a cada X segundos (ex: setInterval de 3 em 3s)
    // Exemplo de uso: GET /api/metrics/short?since=2026-07-21T14:45:00Z
	@RequestMapping("/short")
	public List<SystemMetric> getMetricsShortPolling(@RequestParam(required = false) Instant since) {
		return metricService.getMetricsSince(since);
	}
	
	// 2. LONG POLLING: O frontend chama, o servidor segura até 10s. Assim que responder, o frontend chama de novo na mesma hora!
    // Exemplo de uso: GET /api/metrics/long?since=2026-07-21T14:45:00Z
	@RequestMapping("/long")
	public DeferredResult<List<SystemMetric>> getMetricsLongPolling(@RequestParam(required = false) Instant since) {
		return metricService.getMetricsLongPolling(since);
	}
	
	// 3. Endpoint Auxiliar: Para nós testarmos injetando um ponto no gráfico manualmente pelo Postman/Navegador
	@PostMapping("/test-inject")
	public SystemMetric injectMetric(@RequestParam(defaultValue = "CPU_USAGE")String name, @RequestParam Double value) {
		SystemMetric metric = new SystemMetric();
        metric.setName(name);
        metric.setValue(value);
        return metricService.saveMetric(metric);
	}
	
}
