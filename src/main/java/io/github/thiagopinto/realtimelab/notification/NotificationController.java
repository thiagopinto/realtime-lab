package io.github.thiagopinto.realtimelab.notification;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
	
	private final NotificationService notificationService;
	
	public NotificationController(NotificationService notificationService) {
		this.notificationService = notificationService;
	}
	
	// 1. O Endpoint SSE: Note o produces = TEXT_EVENT_STREAM_VALUE (text/event-stream)
	@GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter streamNotifications() {
		return notificationService.subscribe();
	}
	
	// 2. Endpoint REST for search and retrieve the last 50 system alerts
	@GetMapping("/history")
	public List<SystemAlert> getSystemAlertHistory() {
		return notificationService.getRecentAlerts();
	}
	
	// 3. Endpoint health check for the notification service
	@PostMapping("/health")
	public String healthCheck(@RequestParam(defaultValue = "INFO") String level, 
            @RequestParam(defaultValue = "Alerta de Teste") String title) {
		SystemAlert alert = new SystemAlert();
        alert.setTitle(title);
        alert.setMessage("Este é um evento gerado em tempo real pelo servidor via SSE!");
        alert.setType(SystemAlert.AlertType.valueOf(level.toUpperCase()));

        return notificationService.broadcastAlert(alert).getId();
	}
}
