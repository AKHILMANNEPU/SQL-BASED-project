package com.akhil.prep.dto.response;

import com.akhil.prep.enums.Category;

public record TopicResponse(
        Long id,
        String name,
        Category category
) {}
