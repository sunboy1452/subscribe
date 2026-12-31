package com.yueguanji.backend.dictionaries;

import com.yueguanji.backend.common.ApiException;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DictionaryService {
    private final SystemDictionaryRepository repository;

    public DictionaryService(SystemDictionaryRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<DictionaryResponse> list() {
        return repository.findAllWithItems().stream().map(DictionaryResponse::from).toList();
    }

    @Transactional
    public DictionaryResponse create(DictionaryCreateRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (repository.findByCodeIgnoreCase(code).isPresent()) {
            throw ApiException.conflict("DUPLICATE_DICTIONARY_CODE", "字典编码已存在。");
        }
        SystemDictionary dictionary = new SystemDictionary(code, request.name().trim(), normalized(request.description()), request.enabled());
        return DictionaryResponse.from(repository.save(dictionary));
    }

    @Transactional
    public DictionaryResponse update(String id, DictionaryUpdateRequest request) {
        SystemDictionary dictionary = findDictionary(id, true);
        dictionary.update(request.name().trim(), normalized(request.description()), request.enabled());
        return DictionaryResponse.from(repository.save(dictionary));
    }

    @Transactional
    public void delete(String id) {
        repository.delete(findDictionary(id, false));
    }

    @Transactional
    public DictionaryItemResponse createItem(String dictionaryId, DictionaryItemWriteRequest request) {
        SystemDictionary dictionary = findDictionary(dictionaryId, true);
        String value = request.value().trim();
        ensureUniqueValue(dictionary, value, null);
        SystemDictionaryItem item = new SystemDictionaryItem(request.label().trim(), value, request.sortOrder(), request.enabled(), normalized(request.description()));
        dictionary.addItem(item);
        repository.save(dictionary);
        return DictionaryItemResponse.from(item);
    }

    @Transactional
    public DictionaryItemResponse updateItem(String dictionaryId, String itemId, DictionaryItemWriteRequest request) {
        SystemDictionary dictionary = findDictionary(dictionaryId, true);
        SystemDictionaryItem item = findItem(dictionary, itemId);
        String value = request.value().trim();
        ensureUniqueValue(dictionary, value, itemId);
        item.update(request.label().trim(), value, request.sortOrder(), request.enabled(), normalized(request.description()));
        repository.save(dictionary);
        return DictionaryItemResponse.from(item);
    }

    @Transactional
    public void deleteItem(String dictionaryId, String itemId) {
        SystemDictionary dictionary = findDictionary(dictionaryId, true);
        dictionary.removeItem(findItem(dictionary, itemId));
        repository.save(dictionary);
    }

    private SystemDictionary findDictionary(String id, boolean withItems) {
        return (withItems ? repository.findWithItemsById(id) : repository.findById(id))
                .orElseThrow(() -> ApiException.notFound("DICTIONARY_NOT_FOUND", "未找到该字典分类。"));
    }

    private SystemDictionaryItem findItem(SystemDictionary dictionary, String itemId) {
        return dictionary.getItems().stream()
                .filter(item -> item.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("DICTIONARY_ITEM_NOT_FOUND", "未找到该字典项。"));
    }

    private void ensureUniqueValue(SystemDictionary dictionary, String value, String excludedId) {
        boolean duplicate = dictionary.getItems().stream()
                .anyMatch(item -> !item.getId().equals(excludedId) && item.getValue().equalsIgnoreCase(value));
        if (duplicate) throw ApiException.conflict("DUPLICATE_DICTIONARY_VALUE", "该字典分类下已存在相同键值。");
    }

    private String normalized(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
