package com.prototype.aml.setting;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "holiday")
public class HolidayEntity {
    @Id
    private LocalDate holidayOn;
    private String name;

    protected HolidayEntity() { }

    public HolidayEntity(LocalDate holidayOn, String name) {
        this.holidayOn = holidayOn;
        this.name = name;
    }

    public LocalDate getHolidayOn() { return holidayOn; }

    public String getName() { return name; }
}
