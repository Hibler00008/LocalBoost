package com.localboost.campaign;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import jakarta.validation.constraints.Digits;

public record CampaignRequest(
        @NotBlank(message = "Title is required") @Size(min = 3, max = 140) String title,
        @NotBlank(message = "Description is required") @Size(max = 4000) String description,
        @NotBlank(message = "Category is required") @Size(max = 100) String category,
        @NotBlank(message = "Location is required") @Size(max = 160) String location,
        @NotNull(message = "Budget is required") @DecimalMin(value = "0.0", message = "Budget cannot be negative") @Digits(integer = 10, fraction = 2) BigDecimal budget,
        CampaignStatus status) {}
