package com.prototype.aml.setting;

import com.prototype.aml.core.support.Names;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "watch_entry")
public class WatchEntryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String nameKey;
    private String reason;

    protected WatchEntryEntity() { }

    public WatchEntryEntity(String name, String reason) {
        this.name = name.strip();
        this.nameKey = Names.normalize(name);
        this.reason = reason;
    }

    public Long getId() { return id; }

    public String getName() { return name; }

    public String getReason() { return reason; }
}
