package com.akhil.prep.dto.response;

import com.akhil.prep.enums.Difficulty;
import java.util.List;

public record AttemptQuestionResponse(
        Long id,
        int position,
        String text,
        String topicName,
        Difficulty difficulty,
        List<AttemptOptionResponse> options,
        Long selectedOptionId
) {}
