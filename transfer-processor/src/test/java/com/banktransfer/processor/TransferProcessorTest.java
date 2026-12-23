package com.banktransfer.processor;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

// Plain unit test: neither Spring nor Kafka is started
class TransferProcessorTest {

    private final TransferProcessor processor = new TransferProcessor();

    @ParameterizedTest
    @ValueSource(strings = { "250.00", "10000.00" })
    void approvesAmountUpToTheLimit(String amount) {
        TransferEvent event = event("123", "456", amount);

        assertThat(processor.process(event))
                .contains(new TransferResult(event.id(), TransferStatus.APPROVED, null));
    }

    @Test
    void rejectsAmountGreaterThanTheLimit() {
        TransferEvent event = event("123", "456", "10000.01");

        assertThat(processor.process(event)).contains(
                new TransferResult(event.id(), TransferStatus.REJECTED, "Amount is greater than R$ 10,000"));
    }

    @Test
    void rejectsSameSourceAndDestinationAccount() {
        TransferEvent event = event("123", "123", "250.00");

        assertThat(processor.process(event)).contains(
                new TransferResult(event.id(), TransferStatus.REJECTED, "Source and destination accounts are the same"));
    }

    @Test
    void ignoresOnlyTheEventAlreadyProcessed() {
        TransferEvent event = event("123", "456", "250.00");
        processor.process(event);
        processor.markAsProcessed(event.id());

        assertThat(processor.process(event)).isEmpty();
        // Same data with another id is another transfer
        assertThat(processor.process(event("123", "456", "250.00"))).isPresent();
    }

    @Test
    void eventNotMarkedAsProcessedCanBeRetried() {
        TransferEvent event = event("123", "456", "250.00");
        processor.process(event);

        assertThat(processor.process(event)).isPresent();
    }

    // Known limitation: a restart or a second replica starts with an empty memory
    @Test
    void newInstanceDoesNotKnowEventsProcessedByAnother() {
        TransferEvent event = event("123", "456", "250.00");
        processor.markAsProcessed(event.id());

        assertThat(new TransferProcessor().process(event)).isPresent();
    }

    private static TransferEvent event(String fromAccount, String toAccount, String amount) {
        return new TransferEvent(UUID.randomUUID(), fromAccount, toAccount, new BigDecimal(amount), Instant.now());
    }
}
