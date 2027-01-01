package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class StoredTextsTest {

    private val url = "https://abc.supabase.co"
    private val writtenAt = LocalDateTime.of(2026, 12, 18, 9, 30, 12)
    private val unreadable = listOf("", "{", "[{}]", "[1]")

    @Test
    fun readsBackWrittenSentences() {
        val sentences = listOf(WrittenSentence("s1", url, "jutro \"paczka\"", "Kod\n1234", writtenAt))
        val writtenSentencesText = WrittenSentencesText()

        assertThat(writtenSentencesText.read(writtenSentencesText.textOf(sentences))).isEqualTo(sentences)
        assertThat(unreadable.map { text -> writtenSentencesText.read(text) }).containsOnly(emptyList())
    }

    @Test
    fun readsSentencesKeptByTheOlderVersion() {
        val kept = """[{"id":"s1","url":"$url","text":"paczka","writtenAt":"$writtenAt"}]"""

        assertThat(WrittenSentencesText().read(kept))
            .containsExactly(WrittenSentence("s1", url, "paczka", "", writtenAt))
    }

    @Test
    fun readsBackQueuedOperationsWithTheirEmptyValues() {
        val arguments = mapOf("task_id" to "t1", "seen_date" to null, "whole_schedule" to false, "day" to 16)
        val operations = listOf(QueuedOperation(url, TaskOperation("move_phone_task", arguments)))
        val queuedOperationsText = QueuedOperationsText()

        assertThat(queuedOperationsText.read(queuedOperationsText.textOf(operations))).isEqualTo(operations)
        assertThat(unreadable.map { text -> queuedOperationsText.read(text) }).containsOnly(emptyList())
    }

    @Test
    fun readsBackPlannedNotices() {
        val day = LocalDate.of(2026, 12, 18)
        val tasks = listOf(
            NoticeTask("t1", "Paczka", TaskDue(day, LocalTime.of(18, 0))),
            NoticeTask("t2", "Kran", TaskDue(day, null)),
        )
        val pills = NoticeTask("t3", "Tabletki", TaskDue(day, LocalTime.of(9, 0)), important = true)
        val notices = listOf(
            ReminderNotice(NoticeKind.OVERDUE, writtenAt, tasks),
            ReminderNotice(NoticeKind.TASK, writtenAt, listOf(pills), round = 2),
        )
        val reminderNoticesText = ReminderNoticesText()

        assertThat(reminderNoticesText.read(reminderNoticesText.textOf(notices))).isEqualTo(notices)
        assertThat(unreadable.map { text -> reminderNoticesText.read(text) }).containsOnly(emptyList())
    }

    @Test
    fun readsNoticesKeptByTheOlderVersionAsOrdinaryOnes() {
        val task = """{"id":"t1","title":"Paczka","date":"2026-12-18","time":null}"""
        val kept = """[{"kind":"TASK","moment":"$writtenAt","tasks":[$task]}]"""

        val notice = ReminderNoticesText().read(kept).single()

        assertThat(notice.round).isZero()
        assertThat(notice.tasks.single().important).isFalse()
    }
}
