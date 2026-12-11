package com.akhil.prep.dto.response;

public record CsvImportResponse(
        int importedCount,
        String message
) {}
