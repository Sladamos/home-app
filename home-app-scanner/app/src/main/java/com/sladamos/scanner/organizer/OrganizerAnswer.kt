package com.sladamos.scanner.organizer

enum class OrganizerAnswer(val reply: String) {
    ADDED("added"),
    DONE("done"),
    UNDONE("undone"),
    MOVED("moved"),
    CHANGED("changed"),
    WRONG_TASK("wrong_task"),
    TOO_MANY("too_many"),
    DISCONNECTED("disconnected"),
    OLD_ORGANIZER(""),
    NOT_DELIVERED(""),
}
