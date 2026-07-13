package io.github.thiagopinto.realtimelab.chat;

import java.util.List;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class ChatController {
	private final ChatService chatService;
	
	public ChatController(ChatService chatService) {
		this.chatService = chatService;
	}

	@MessageMapping("/chat.send")
	@SendTo("/topic/messages")
	public ChatMessage sendMessage(@Payload ChatMessage message) {
		return chatService.processAndSaveMessage(message);
	}
	
	@GetMapping("/api/chat/history")
	@ResponseBody
	public List<ChatMessage> getChatHistory() {
		return chatService.getRecentMessages();
	}
	
	
}


