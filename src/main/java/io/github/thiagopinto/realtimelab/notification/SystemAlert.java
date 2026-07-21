package io.github.thiagopinto.realtimelab.notification;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "system_alerts")
public class SystemAlert {

	public enum AlertType {
		INFO, WARNING, ERROR, CRITICAL
	}

	public SystemAlert(String id, String title, String message, AlertType type, Instant timestamp) {
		this.id = id;
		this.title = title;
		this.message = message;
		this.type = type;
		this.timestamp = timestamp;
	}

	public SystemAlert() {
	}

	@Id
	private String id;
	private String title;
	private String message;
	private AlertType type;
	@Indexed
	private Instant timestamp;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public AlertType getType() {
		return type;
	}

	public void setType(AlertType type) {
		this.type = type;
	}

	public Instant getTimestamp() {
		return timestamp;
	}

	public void setTimestamp(Instant timestamp) {
		this.timestamp = timestamp;
	}

}
