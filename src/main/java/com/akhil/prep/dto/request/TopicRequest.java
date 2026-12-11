package com.akhil.prep.dto.request;

import com.akhil.prep.enums.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TopicRequest(
        @NotBlank(message = "Topic name is required")
        @Size(max = 100)
        String name,

        @NotNull(message = "Category is required")
        Category category
) {}
