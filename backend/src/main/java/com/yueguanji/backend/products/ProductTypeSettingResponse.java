package com.yueguanji.backend.products;

public record ProductTypeSettingResponse(String name, String imageUrl, int sortOrder) {
    public static ProductTypeSettingResponse from(ProductTypeSetting setting) {
        return new ProductTypeSettingResponse(setting.getName(), setting.getImageUrl(), setting.getSortOrder());
    }
}
