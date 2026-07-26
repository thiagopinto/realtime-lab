package io.github.thiagopinto.realtimelab.chat;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;


@Document(collection = "chat_messages")
public class ChatMessage {
	
	public ChatMessage() {
		super();
		// TODO Auto-generated constructor stub
	}
	public ChatMessage(String sender, String content, Instant timestamp, MessageType type) {
		super();
		this.sender = sender;
		this.content = content;
		this.timestamp = timestamp;
		this.type = type;
	}
	public enum MessageType {
		CHAT,
		JOIN,
		LEAVE
	}
	
	@Id
	private String id;
	private String sender;
	private String content;
	@Indexed
	private Instant timestamp;
	private MessageType type;
	public String getId() {
		return id;
	}
	public void setId(String id) {
		this.id = id;
	}
	public String getSender() {
		return sender;
	}
	public void setSender(String sender) {
		this.sender = sender;
	}
	public String getContent() {
		return content;
	}
	public void setContent(String content) {
		this.content = content;
	}
	public Instant getTimestamp() {
		return timestamp;
	}
	public void setTimestamp(Instant timestamp) {
		this.timestamp = timestamp;
	}
	public MessageType getType() {
		return type;
	}
	public void setType(MessageType type) {
		this.type = type;
	}
	
	private String recipient;
	
	public String getRecipient() {
		return recipient;
	}
	public void setRecipient(String recipient) {
		this.recipient = recipient;
	}

}
