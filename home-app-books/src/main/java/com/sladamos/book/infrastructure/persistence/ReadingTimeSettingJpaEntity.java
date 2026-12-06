package com.sladamos.book.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reading_time_setting")
public class ReadingTimeSettingJpaEntity {

    @Id
    private Integer id;

    @Column(name = "pace", nullable = false, length = 12)
    private String pace;

    protected ReadingTimeSettingJpaEntity() {}

    public ReadingTimeSettingJpaEntity(Integer id) {
        this.id = id;
    }

    public String getPace() {
        return pace;
    }

    public void setPace(String pace) {
        this.pace = pace;
    }
}
