package io.github.thiagopinto.realtimelab.notification;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class NotificationService {
	private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

	private final SystemAlertRepository systemAlertRepository;

	// List thread-safe listeners for system alerts
	private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

	public NotificationService(SystemAlertRepository systemAlertRepository) {
		this.systemAlertRepository = systemAlertRepository;
	}

	// 1. Method to add a new listener for system alerts
	public SseEmitter subscribe() {
		// Timeout 1 hour (3600000 ms). 0L means no timeout.
		SseEmitter emitter = new SseEmitter(3600000L);

		this.emitters.add(emitter);
		logger.info("New subscriber added. Total subscribers: {}", emitters.size());

		// Remove the emitter from the list when it completes or times out
		emitter.onCompletion(() -> {
			this.emitters.remove(emitter);
			logger.info("Subscriber removed (completed). Total subscribers: {}", emitters.size());
		});

		// Remove the emitter from the list when it times out
		emitter.onTimeout(() -> {
			this.emitters.remove(emitter);
			logger.info("Subscriber removed (timeout). Total subscribers: {}", emitters.size());
		});

		// Remove the emitter from the list when it encounters an error
		emitter.onError((e) -> {
			this.emitters.remove(emitter);
			logger.info("Subscriber removed (error). Total subscribers: {} error {}", emitters.size(), e.getMessage());
		});

		return emitter;
	}

	public SystemAlert broadcastAlert(SystemAlert alert) {

		alert.setId(null); // Ensure the ID is null so that MongoDB generates a new one
		alert.setTimestamp(Instant.now()); // Set the current timestamp

		// Save the alert to the database
		SystemAlert savedAlert = systemAlertRepository.save(alert);
		logger.info("Broadcasting alert: {}", savedAlert.getTitle());

		// Notify all subscribers
		for (SseEmitter emitter : emitters) {
			try {
				emitter.send(savedAlert);
			} catch (Exception e) {
				logger.error("Error sending alert to subscriber: {}", e.getMessage());
				this.emitters.remove(emitter);
			}
		}

		return savedAlert;
	}

	public List<SystemAlert> getRecentAlerts() {
		return systemAlertRepository.findTop50ByOrderByTimestampDesc();
	}

}
