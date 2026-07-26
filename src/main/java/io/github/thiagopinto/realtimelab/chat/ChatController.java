package io.github.thiagopinto.realtimelab.chat;

import java.util.List;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class ChatController {
	private final ChatService chatService;
	private final SimpMessageSendingOperations messagingTemplate;
	
	public ChatController(ChatService chatService, SimpMessageSendingOperations messagingTemplate) {
		this.chatService = chatService;
		this.messagingTemplate = messagingTemplate;
	}
	
	@MessageMapping("/chat.addUser")
	public void addUser(@Payload ChatMessage message, SimpMessageHeaderAccessor headerAccessor) {
        // Guardamos o nome do remetente na sessão STOMP daquele usuário na memória do servidor!
        headerAccessor.getSessionAttributes().put("username", message.getSender());
        ChatMessage savedMessage = chatService.processAndSaveMessage(message);
        messagingTemplate.convertAndSend("/topic/messages", savedMessage);
    }

	@MessageMapping("/chat.send")
	public void sendMessage(@Payload ChatMessage message) {
		ChatMessage savedMessage = chatService.processAndSaveMessage(message);
		
		if (message.getRecipient() != null && !message.getRecipient().trim().isEmpty()) {
			// Envia para o destinatário
			messagingTemplate.convertAndSend("/queue/private/" + message.getRecipient().trim(), savedMessage);
			// Envia também de volta para o remetente para ele ver a mensagem privada que mandou no chat
			messagingTemplate.convertAndSend("/queue/private/" + message.getSender().trim(), savedMessage);
		} else {
			// Mensagem pública para a sala
			messagingTemplate.convertAndSend("/topic/messages", savedMessage);
		}
	}
	
	@GetMapping("/api/chat/history")
	@ResponseBody
	public List<ChatMessage> getChatHistory() {
		return chatService.getRecentMessages();
	}
	
	
}


