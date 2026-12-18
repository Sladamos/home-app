package com.sladamos.scanner.organizer

data class TaskRecurrence(val kind: RecurrenceKind, val every: TaskInterval, val schedule: TaskSchedule?)
