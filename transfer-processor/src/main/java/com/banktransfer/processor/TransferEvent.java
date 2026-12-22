package com.banktransfer.processor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// Copy of the event published by transfer-api: the services share the JSON format, not code
public record TransferEvent(
        UUID id,
        String fromAccount,
        String toAccount,
        BigDecimal amount,
        Instant createdAt) {
}
