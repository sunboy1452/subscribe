package com.yueguanji.backend.dictionaries;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

@Entity
@Table(name = "system_dictionary_items", uniqueConstraints = @UniqueConstraint(columnNames = {"dictionary_id", "item_value"}))
public class SystemDictionaryItem {
    @Id
    @Column(length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dictionary_id", nullable = false)
    private SystemDictionary dictionary;

    @Column(nullable = false, length = 100)
    private String label;

    @Column(name = "item_value", nullable = false, length = 160)
    private String value;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean enabled;

    @Column(length = 500)
    private String description;

    protected SystemDictionaryItem() {}

    public SystemDictionaryItem(String label, String value, int sortOrder, boolean enabled, String description) {
        this.id = UUID.randomUUID().toString();
        this.label = label;
        this.value = value;
        this.sortOrder = sortOrder;
        this.enabled = enabled;
        this.description = description;
    }

    public void update(String label, String value, int sortOrder, boolean enabled, String description) {
        this.label = label;
        this.value = value;
        this.sortOrder = sortOrder;
        this.enabled = enabled;
        this.description = description;
    }

    void attachTo(SystemDictionary dictionary) { this.dictionary = dictionary; }

    public String getId() { return id; }
    public String getLabel() { return label; }
    public String getValue() { return value; }
    public int getSortOrder() { return sortOrder; }
    public boolean isEnabled() { return enabled; }
    public String getDescription() { return description; }
}
