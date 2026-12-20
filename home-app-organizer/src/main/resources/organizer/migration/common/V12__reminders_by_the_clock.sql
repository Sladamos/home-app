ALTER TABLE organizer.task ADD COLUMN remind_before_minutes INTEGER;
ALTER TABLE organizer.task ADD COLUMN remind_every_minutes INTEGER;

ALTER TABLE organizer.reminder_setting ADD COLUMN quiet BOOLEAN DEFAULT TRUE NOT NULL;
ALTER TABLE organizer.reminder_setting ADD COLUMN quiet_from TIME DEFAULT '22:00:00' NOT NULL;
ALTER TABLE organizer.reminder_setting ADD COLUMN quiet_to TIME DEFAULT '08:00:00' NOT NULL;

ALTER TABLE organizer.task_completion ADD COLUMN forgotten_on DATE;
