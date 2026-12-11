package com.akhil.prep.dto.request;

import com.akhil.prep.enums.Difficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record QuestionRequest(
        @NotNull(message = "Topic ID is required")
        Long topicId,

        @NotBlank(message = "Question text is required")
        String text,

        @NotNull(message = "Difficulty is required")
        Difficulty difficulty,

        String explanation,

        @NotNull(message = "Options are required")
        @Size(min = 4, max = 4, message = "A question must have exactly 4 options")
        @Valid
        List<OptionRequest> options
) {}
