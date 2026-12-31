package com.yueguanji.backend.products;

public record ProductBatchUpdateResponse(int updatedCount, int skippedCount, int offShelfCount) {}
