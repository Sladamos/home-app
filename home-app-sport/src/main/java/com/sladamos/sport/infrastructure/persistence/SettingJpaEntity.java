package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "SportSetting")
@Table(schema = "sport", name = "setting")
public class SettingJpaEntity {

    @Id
    @Column(name = "name")
    private String name;

    @Column(name = "setting_value")
    private String value;

    protected SettingJpaEntity() {}

    public SettingJpaEntity(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
