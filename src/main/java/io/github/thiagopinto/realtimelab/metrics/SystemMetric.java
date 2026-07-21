package io.github.thiagopinto.realtimelab.metrics;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "system_metrics")
public class SystemMetric {
	
	@Id
	private String id;
	private String name;
	private double value;
	private Instant timestamp;

	public SystemMetric(String id, String name, double value, Instant timestamp) {
		this.id = id;
		this.name = name;
		this.value = value;
		this.timestamp = timestamp;
	}
	
	public SystemMetric() {
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public double getValue() {
		return value;
	}

	public void setValue(double value) {
		this.value = value;
	}

	public Instant getTimestamp() {
		return timestamp;
	}

	public void setTimestamp(Instant timestamp) {
		this.timestamp = timestamp;
	}
	
}
