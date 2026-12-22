package com.banktransfer.processor;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

@Component
public class TransferProcessor {

    private static final BigDecimal LIMIT = new BigDecimal("10000");

    // In memory only: lost on restart and not shared between replicas
    private final Set<UUID> processedIds = ConcurrentHashMap.newKeySet();

    // Returns empty when the event was already processed
    public Optional<TransferResult> process(TransferEvent event) {
        if (processedIds.contains(event.id())) {
            return Optional.empty();
        }
        return Optional.of(applyRules(event));
    }

    // Separate from process() so that an event can be retried if publishing its result fails
    public void markAsProcessed(UUID id) {
        processedIds.add(id);
    }

    private TransferResult applyRules(TransferEvent event) {
        if (event.fromAccount().equals(event.toAccount())) {
            return new TransferResult(event.id(), TransferStatus.REJECTED, "Source and destination accounts are the same");
        }
        if (event.amount().compareTo(LIMIT) > 0) {
            return new TransferResult(event.id(), TransferStatus.REJECTED, "Amount is greater than R$ 10,000");
        }
        return new TransferResult(event.id(), TransferStatus.APPROVED, null);
    }
}
