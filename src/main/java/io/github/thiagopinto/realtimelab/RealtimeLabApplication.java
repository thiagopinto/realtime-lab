package io.github.thiagopinto.realtimelab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RealtimeLabApplication {


	public static void main(String[] args) {
		SpringApplication.run(RealtimeLabApplication.class, args);
	}

}
