package com.akhil.prep.dto.response;

public record ReviewOptionResponse(
        Long id,
        String text,
        boolean correct
) {}
