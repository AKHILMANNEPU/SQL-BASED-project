package com.akhil.prep.dto.response;

public record AdminOptionResponse(
        Long id,
        String text,
        boolean correct
) {}
