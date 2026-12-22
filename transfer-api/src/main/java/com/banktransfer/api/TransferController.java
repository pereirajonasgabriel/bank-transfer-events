package com.banktransfer.api;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransferController {

    private final TransferPublisher publisher;

    public TransferController(TransferPublisher publisher) {
        this.publisher = publisher;
    }

    // 202 Accepted: the event was stored in Kafka, but it will be processed later
    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, UUID> create(@Valid @RequestBody TransferRequest request) {
        TransferEvent event = new TransferEvent(
                UUID.randomUUID(),
                request.fromAccount(),
                request.toAccount(),
                request.amount(),
                Instant.now());
        publisher.publish(event);
        return Map.of("id", event.id());
    }
}
