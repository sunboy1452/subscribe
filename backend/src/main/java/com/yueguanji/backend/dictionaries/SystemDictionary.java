package com.yueguanji.backend.dictionaries;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "system_dictionaries", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class SystemDictionary {
    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 80)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean enabled;

    @OneToMany(mappedBy = "dictionary", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, label ASC")
    private List<SystemDictionaryItem> items = new ArrayList<>();

    protected SystemDictionary() {}

    public SystemDictionary(String code, String name, String description, boolean enabled) {
        this.id = UUID.randomUUID().toString();
        this.code = code;
        this.name = name;
        this.description = description;
        this.enabled = enabled;
    }

    public void update(String name, String description, boolean enabled) {
        this.name = name;
        this.description = description;
        this.enabled = enabled;
    }

    public void addItem(SystemDictionaryItem item) {
        item.attachTo(this);
        items.add(item);
    }

    public void removeItem(SystemDictionaryItem item) {
        items.remove(item);
        item.attachTo(null);
    }

    public String getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isEnabled() { return enabled; }
    public List<SystemDictionaryItem> getItems() { return items; }
}
