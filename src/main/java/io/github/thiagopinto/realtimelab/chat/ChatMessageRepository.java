package io.github.thiagopinto.realtimelab.chat;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {
	
	List<ChatMessage> findTop50ByOrderByTimestampDesc();	

}
