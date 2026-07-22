package io.github.thiagopinto.realtimelab.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

	@Override
	public void configureMessageBroker(MessageBrokerRegistry config) {
		config.enableSimpleBroker("/topic", "/queue"); // Prefixo para tópicos de mensagens
		config.setApplicationDestinationPrefixes("/app"); // Prefixo para destinos de aplicação
		config.setUserDestinationPrefix("/user"); // Prefixo para mensagens direcionadas a usuários específicos
	}

	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws") // Endpoint para conexão WebSocket
				.setAllowedOriginPatterns("*") // Perm)ite todas as origens (CORS)
				.withSockJS(); // Habilita fallback para SockJS
	}

}
