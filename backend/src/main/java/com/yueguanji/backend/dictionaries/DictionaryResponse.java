package com.yueguanji.backend.dictionaries;

import java.util.List;

public record DictionaryResponse(
        String id,
        String code,
        String name,
        String description,
        boolean enabled,
        int itemCount,
        List<DictionaryItemResponse> items) {

    public static DictionaryResponse from(SystemDictionary dictionary) {
        List<DictionaryItemResponse> items = dictionary.getItems().stream().map(DictionaryItemResponse::from).toList();
        return new DictionaryResponse(dictionary.getId(), dictionary.getCode(), dictionary.getName(), dictionary.getDescription(), dictionary.isEnabled(), items.size(), items);
    }
}
