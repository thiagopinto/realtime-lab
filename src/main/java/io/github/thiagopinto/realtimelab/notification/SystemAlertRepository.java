package io.github.thiagopinto.realtimelab.notification;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface SystemAlertRepository extends MongoRepository<SystemAlert, String> {

	List<SystemAlert> findTop50ByOrderByTimestampDesc();
}
