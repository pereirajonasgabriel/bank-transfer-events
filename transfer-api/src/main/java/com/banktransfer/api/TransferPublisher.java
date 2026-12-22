package com.banktransfer.api;

import java.util.concurrent.ExecutionException;

import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class TransferPublisher {

    static final String TOPIC = "transfers.requested";

    private final KafkaTemplate<String, TransferEvent> kafkaTemplate;

    public TransferPublisher(KafkaTemplate<String, TransferEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // The key is the source account, so events from the same account keep their order
    public void publish(TransferEvent event) {
        try {
            // send() is asynchronous: get() waits for the broker to confirm the event
            kafkaTemplate.send(TOPIC, event.fromAccount(), event).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TransferPublishException(e);
        } catch (ExecutionException | KafkaException e) {
            throw new TransferPublishException(e);
        }
    }
}
