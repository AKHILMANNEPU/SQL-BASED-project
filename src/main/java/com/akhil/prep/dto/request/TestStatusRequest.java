package com.akhil.prep.dto.request;

import com.akhil.prep.enums.TestStatus;
import jakarta.validation.constraints.NotNull;

public record TestStatusRequest(
        @NotNull(message = "Status is required")
        TestStatus status
) {}
