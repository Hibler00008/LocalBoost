package com.localboost.application;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import jakarta.validation.constraints.Digits;

public record ApplicationRequest(
        @NotBlank(message = "Proposal is required") @Size(max = 3000) String proposal,
        @NotNull(message = "Offered price is required")
        @DecimalMin(value = "0.0", message = "Offered price cannot be negative") @Digits(integer = 10, fraction = 2) BigDecimal offeredPrice) {}
