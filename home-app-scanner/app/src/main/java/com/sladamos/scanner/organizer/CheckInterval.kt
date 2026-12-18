package com.sladamos.scanner.organizer

import com.sladamos.scanner.R

enum class CheckInterval(val label: Int, val minutes: Long) {
    QUARTER(R.string.organizer_every_15_minutes, 15),
    HALF_HOUR(R.string.organizer_every_30_minutes, 30),
    HOUR(R.string.organizer_every_hour, 60),
    THREE_HOURS(R.string.organizer_every_3_hours, 180),
    SIX_HOURS(R.string.organizer_every_6_hours, 360),
}
