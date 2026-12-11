package com.akhil.prep.dto.response;

import com.akhil.prep.enums.Role;
import java.time.Instant;

public record UserProfileResponse(
        Long id,
        String name,
        String email,
        Role role,
        Instant createdAt
) {}
