package com.akhil.prep.dto.response;

import com.akhil.prep.enums.Role;

public record AuthResponse(
        String token,
        Role role,
        String name,
        String email
) {}
