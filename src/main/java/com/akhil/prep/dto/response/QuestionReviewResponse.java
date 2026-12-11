package com.akhil.prep.dto.response;

import com.akhil.prep.enums.Difficulty;
import java.util.List;

public record QuestionReviewResponse(
        Long questionId,
        int position,
        String text,
        String topicName,
        Difficulty difficulty,
        Long selectedOptionId,
        Long correctOptionId,
        boolean correct,
        boolean skipped,
        String explanation,
        List<ReviewOptionResponse> options
) {}
