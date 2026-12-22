package com.prototype.aml.customer;

import com.prototype.aml.core.model.Customer;
import com.prototype.aml.core.model.CustomerType;
import com.prototype.aml.core.support.Names;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "customer")
public class CustomerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String nameKey;
    @Enumerated(EnumType.STRING)
    private CustomerType type;
    private int typeScore;
    private int countryScore;
    private int channelScore;
    private LocalDate lastCddOn;
    private String lastCddBy;
    private Instant createdAt;
    @Version
    private long version;

    protected CustomerEntity() { }

    public CustomerEntity(String name, CustomerType type, int typeScore, int countryScore, int channelScore, Instant now) {
        this.name = name.strip();
        this.nameKey = Names.normalize(name);
        this.type = type;
        this.typeScore = typeScore;
        this.countryScore = countryScore;
        this.channelScore = channelScore;
        this.createdAt = now;
    }

    public void completeCdd(LocalDate on, String by) {
        this.lastCddOn = on;
        this.lastCddBy = by;
    }

    public Customer toModel() { return new Customer(id, name, type, typeScore, countryScore, channelScore, lastCddOn); }

    public Long getId() { return id; }

    public String getName() { return name; }

    public String getLastCddBy() { return lastCddBy; }
}
