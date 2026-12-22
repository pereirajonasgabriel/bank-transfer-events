package com.banktransfer.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferEvent(
        UUID id,
        String fromAccount,
        String toAccount,
        BigDecimal amount,
        Instant createdAt) {
}
