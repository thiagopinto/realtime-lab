package io.github.thiagopinto.realtimelab.metrics;

import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@Profile("dev")
public class CpuMetricSimulator {
	
	private static final Logger logger = LoggerFactory.getLogger(CpuMetricSimulator.class);
	
	private final MetricService metricService;
	private final Random random = new Random();
	
	//Começa com 50% de CPU e varia entre 0 e 100%
	private double currentCpuUsage = 50.0;
	
	public CpuMetricSimulator(MetricService metricService) {
		this.metricService = metricService;
	}
	
	// Simula a variação do uso de CPU a cada 5 segundos
	@Scheduled(fixedRate = 5000)
	public void generateCpuMetric() {
		// Variação aleatória entre -5% e +5%
		double variation = (random.nextDouble() * 10) - 5;
		currentCpuUsage += variation;
		
		// Garante que o valor fique entre 0 e 100
		if (currentCpuUsage < 0) currentCpuUsage = 0;
		if (currentCpuUsage > 100) currentCpuUsage = 100;
		
		//Arrendonda para 2 casas decimais
		currentCpuUsage = Math.round(currentCpuUsage * 100.0) / 100.0;
		
		SystemMetric cpuMetric = new SystemMetric();
		cpuMetric.setName("CPU_USAGE");
		cpuMetric.setValue(currentCpuUsage);
		
		metricService.saveMetric(cpuMetric);
		
		logger.info("Simulated CPU usage metric: {}%", currentCpuUsage);
	}

}
