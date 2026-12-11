package com.akhil.prep.dto.request;

import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import jakarta.validation.constraints.Min;

import java.util.List;

public record AddTestQuestionsRequest(
        List<Long> questionIds,
        Long topicId,
        Category category,
        Difficulty difficulty,
        @Min(value = 1, message = "Random count must be at least 1")
        Integer randomCount
) {}
