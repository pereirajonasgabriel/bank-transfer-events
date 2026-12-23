package com.banktransfer.processor;

import java.util.UUID;

// reason is null when the transfer is approved
public record TransferResult(UUID id, TransferStatus status, String reason) {
}
