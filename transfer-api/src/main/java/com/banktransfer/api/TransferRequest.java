package com.banktransfer.api;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TransferRequest(
        @NotBlank String fromAccount,
        @NotBlank String toAccount,
        // @DecimalMin accepts null, so @NotNull is also needed
        @NotNull @DecimalMin("0.01") BigDecimal amount) {
}
