package io.github.thiagopinto.realtimelab.chat;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("sandbox")
public class ChatDataSeeder implements CommandLineRunner {

	private final ChatService chatService;
	private static final Logger logger = LoggerFactory.getLogger(ChatDataSeeder.class);

	public ChatDataSeeder(ChatService chatService) {
		this.chatService = chatService;
	}

	@Override
	public void run(String... args) throws Exception {
		logger.info("Seeding chat messages for development environment...");
		
		// 1. Create a few sample chat messages
		ChatMessage messageTest = new ChatMessage();
		messageTest.setSender("Test User");
		messageTest.setContent("Hello, this is a test message!");
		messageTest.setType(ChatMessage.MessageType.CHAT);
		
		// 2. Save the sample chat messages to the database
		chatService.processAndSaveMessage(messageTest);
		
		// 3. List recently saved messages
		List<ChatMessage> messages = chatService.getRecentMessages();
		
		logger.info("Recently saved messages:{}", messages.size());
		for (ChatMessage msg : messages) {
			logger.info("Message from {}: {} as {}", msg.getSender(), msg.getContent(), msg.getTimestamp());
		}
		
	}

}
