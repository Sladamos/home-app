package com.sladamos.scanner.organizer

enum class OrganizerAnswer(val reply: String) {
    ADDED("added"),
    DONE("done"),
    UNDONE("undone"),
    MOVED("moved"),
    CHANGED("changed"),
    SAVED("saved"),
    SETTLED("settled"),
    RESTORED("restored"),
    WRONG_TASK("wrong_task"),
    WRONG_NOTE("wrong_note"),
    WRONG_ITEM("wrong_item"),
    WRONG_LIST("wrong_list"),
    MISSING("missing"),
    TOO_MANY("too_many"),
    DISCONNECTED("disconnected"),
    OLD_ORGANIZER(""),
    NOT_DELIVERED(""),
}
