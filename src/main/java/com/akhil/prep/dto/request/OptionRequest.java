package com.akhil.prep.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OptionRequest(
        @NotBlank(message = "Option text is required")
        @Size(max = 500)
        String text,
        boolean correct
) {}
