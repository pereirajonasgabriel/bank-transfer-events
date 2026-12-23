package com.banktransfer.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

// Uses the real TransferProcessor. KafkaTemplate is a mock, so Kafka is not needed
class TransferListenerTest {

    private final TransferEvent event =
            new TransferEvent(UUID.randomUUID(), "123", "456", new BigDecimal("250.00"), Instant.now());
    private final ConsumerRecord<String, TransferEvent> record =
            new ConsumerRecord<>("transfers.requested", 0, 0, "123", event);

    private final TransferProcessor processor = new TransferProcessor();
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, TransferResult> kafkaTemplate = mock(KafkaTemplate.class);
    private final TransferListener listener = new TransferListener(processor, kafkaTemplate);

    @Test
    void publishesResultAndMarksEventAsProcessed() throws Exception {
        // A completed future means the broker confirmed the result
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));

        listener.onTransferRequested(record);

        verify(kafkaTemplate).send("transfers.processed", "123",
                new TransferResult(event.id(), TransferStatus.APPROVED, null));
        assertThat(processor.process(event)).isEmpty();
    }

    @Test
    void doesNotMarkEventWhenBrokerDoesNotConfirm() {
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("no confirmation")));

        assertThatThrownBy(() -> listener.onTransferRequested(record)).isInstanceOf(ExecutionException.class);

        assertThat(processor.process(event)).isPresent();
    }

    @Test
    void duplicateEventPublishesNothing() throws Exception {
        processor.markAsProcessed(event.id());

        listener.onTransferRequested(record);

        verifyNoInteractions(kafkaTemplate);
    }
}
