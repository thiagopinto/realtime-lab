package io.github.thiagopinto.realtimelab.chat;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;


@Service
public class ChatService {
	
	private static final Logger log = LoggerFactory.getLogger(ChatService.class);
	private final ChatMessageRepository chatMessageRepository;
	
	public ChatService(ChatMessageRepository chatMessageRepository) {
		this.chatMessageRepository = chatMessageRepository;
	}
	
	public ChatMessage processAndSaveMessage(ChatMessage message) {
		// 1. Blindagem de integridade: Rejeita mensagens sem remetente ou com conteúdo vazio/espaços		
		if (message.getSender() == null || message.getSender().trim().isEmpty()) {
			log.warn("Mensagem rejeitada: remetente ausente.");
			throw new IllegalArgumentException("O remetente da mensagem não pode ser nulo ou vazio.");
		}
		
		if (message.getType() == ChatMessage.MessageType.CHAT && 
				(message.getContent() == null || message.getContent().trim().isEmpty())) {
			log.warn("Mensagem rejeitada: conteúdo ausente.");
			throw new IllegalArgumentException("O conteúdo da mensagem não pode ser nulo ou vazio.");
		}
		
		message.setId(null); // Ensure the ID is null so that MongoDB generates a new one
		message.setTimestamp(Instant.now());
		log.info("Processando mensagem do tipo [{}] de [{}]", message.getType(), message.getSender());
		return chatMessageRepository.save(message);
	}
	
	public List<ChatMessage> getRecentMessages() {
		return chatMessageRepository.findTop50ByOrderByTimestampDesc();
	}

}
