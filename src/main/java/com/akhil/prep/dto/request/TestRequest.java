package com.akhil.prep.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TestRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 150)
        String title,

        @Size(max = 500)
        String description,

        @NotNull(message = "Duration is required")
        @Min(value = 1, message = "Duration must be at least 1 minute")
        Integer durationMin,

        @NotNull(message = "Marks per question is required")
        @DecimalMin(value = "0.25", message = "Marks per question must be positive")
        BigDecimal marksPerQ,

        @NotNull(message = "Negative marks is required")
        @DecimalMin(value = "0.00", message = "Negative marks cannot be negative")
        BigDecimal negativeMarks
) {}
