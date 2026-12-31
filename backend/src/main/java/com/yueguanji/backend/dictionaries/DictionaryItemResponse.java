package com.yueguanji.backend.dictionaries;

public record DictionaryItemResponse(String id, String label, String value, int sortOrder, boolean enabled, String description) {
    public static DictionaryItemResponse from(SystemDictionaryItem item) {
        return new DictionaryItemResponse(item.getId(), item.getLabel(), item.getValue(), item.getSortOrder(), item.isEnabled(), item.getDescription());
    }
}
