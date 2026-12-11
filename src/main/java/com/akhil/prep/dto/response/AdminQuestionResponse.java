package com.akhil.prep.dto.response;

import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import java.util.List;

public record AdminQuestionResponse(
        Long id,
        Long topicId,
        String topicName,
        Category category,
        String text,
        Difficulty difficulty,
        String explanation,
        List<AdminOptionResponse> options
) {}
