package com.akhil.prep.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SaveAnswerRequest(
        @NotNull(message = "Question ID is required")
        Long questionId,

        Long optionId,

        @Min(value = 0, message = "Time spent cannot be negative")
        Integer timeSpent
) {}
