package io.github.thiagopinto.realtimelab.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Component
public class WebSocketChatEventListener {

	private final Logger logger = LoggerFactory.getLogger(WebSocketChatEventListener.class);

	private final SimpMessageSendingOperations messagingTemplate;
	private final ChatService chatService;

	WebSocketChatEventListener(ChatService chatService, SimpMessageSendingOperations messagingTemplate) {
		this.chatService = chatService;
		this.messagingTemplate = messagingTemplate;
	}
	
	@EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        // 1. Extraímos os cabeçalhos da sessão que acabou de ser encerrada
        SimpMessageHeaderAccessor headerAccessor = SimpMessageHeaderAccessor.wrap(event.getMessage());
        
        // 2. Recuperamos o nome que guardamos lá no método addUser do ChatController
        String username = (String) headerAccessor.getSessionAttributes().get("username");

        if (username != null) {
            logger.info("Desconexão detectada! Usuário [{}] abandonou o WebSocket.", username);

            // 3. Montamos um evento de saída (LEAVE)
            ChatMessage leaveMessage = new ChatMessage();
            leaveMessage.setSender(username);
            leaveMessage.setType(ChatMessage.MessageType.LEAVE);

            // 4. Salvamos no MongoDB e enriquecemos com timestamp via Service
            ChatMessage savedMessage = chatService.processAndSaveMessage(leaveMessage);

            // 5. Disparamos programaticamente para todos que continuam conectados na sala!
            messagingTemplate.convertAndSend("/topic/messages", savedMessage);
        }
    }

}
