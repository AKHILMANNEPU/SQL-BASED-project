package com.akhil.prep.dto.response;

import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import com.akhil.prep.enums.TestStatus;
import java.math.BigDecimal;
import java.util.List;

public record TestSummaryResponse(
        Long id,
        String title,
        String description,
        Integer durationMin,
        BigDecimal marksPerQ,
        BigDecimal negativeMarks,
        TestStatus status,
        int questionCount,
        List<Category> categories,
        List<Difficulty> difficulties
) {}
