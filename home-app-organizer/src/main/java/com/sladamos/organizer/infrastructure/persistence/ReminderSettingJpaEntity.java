package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalTime;

@Entity(name = "OrganizerReminderSetting")
@Table(schema = "organizer", name = "reminder_setting")
public class ReminderSettingJpaEntity {

    public static final int ONLY_ROW = 1;

    @Id
    private Integer id;

    @Column(name = "reminder_hour", nullable = false)
    private LocalTime reminderHour;

    @Column(name = "desktop_notices", nullable = false)
    private boolean desktopNotices;

    @Column(name = "quiet", nullable = false)
    private boolean quiet;

    @Column(name = "quiet_from", nullable = false)
    private LocalTime quietFrom;

    @Column(name = "quiet_to", nullable = false)
    private LocalTime quietTo;

    protected ReminderSettingJpaEntity() {}

    public LocalTime getReminderHour() {
        return reminderHour;
    }

    public void setReminderHour(LocalTime reminderHour) {
        this.reminderHour = reminderHour;
    }

    public boolean isDesktopNotices() {
        return desktopNotices;
    }

    public void setDesktopNotices(boolean desktopNotices) {
        this.desktopNotices = desktopNotices;
    }

    public boolean isQuiet() {
        return quiet;
    }

    public void setQuiet(boolean quiet) {
        this.quiet = quiet;
    }

    public LocalTime getQuietFrom() {
        return quietFrom;
    }

    public void setQuietFrom(LocalTime quietFrom) {
        this.quietFrom = quietFrom;
    }

    public LocalTime getQuietTo() {
        return quietTo;
    }

    public void setQuietTo(LocalTime quietTo) {
        this.quietTo = quietTo;
    }
}
