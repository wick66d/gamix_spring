package com.wick66d.gamix_spring.rabbitMQ;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxMessage, Long> {
List<OutboxMessage> findTop50ByProcessedAtIsNullOrderByCreatedAtAsc();
}
