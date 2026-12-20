package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.organizer.AgendaStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ChecklistsTextTest {

    private val samples = ChecklistSamples()
    private val checklistsText = ChecklistsText()
    private val checklistsReader = ChecklistsReader(checklistsText)
    private val unreadable = listOf("", "{", "[{}]", "[1]", "{}")

    @Test
    fun readsBackKnownChecklists() {
        val empty = Checklist("empty", "Pusta \"lista\"", ChecklistKind.ONE_TIME, emptyList())
        val knownChecklists = KnownChecklists(samples.url, listOf(samples.pool, empty))

        assertThat(checklistsText.readKnown(checklistsText.textOfKnown(knownChecklists))).isEqualTo(knownChecklists)
        assertThat(unreadable.mapNotNull { text -> checklistsText.readKnown(text) }).isEmpty()
    }

    @Test
    fun readsBackChanges() {
        val checklistChanges = listOf(
            samples.ticked("pool", "goggles", "flip-flops"),
            samples.added("pool", ChecklistItem("cap", "Czepek", false)),
            samples.moved("shopping", ChecklistChangeKind.ARCHIVED),
        )

        assertThat(checklistsText.readChanges(checklistsText.textOfChanges(checklistChanges)))
            .isEqualTo(checklistChanges)
        assertThat(unreadable.flatMap { text -> checklistsText.readChanges(text) }).isEmpty()
    }

    @Test
    fun sendsOnlyWhatChangedInAnItem() {
        val items = listOf(ChecklistItemChange("a", null, true), ChecklistItemChange("b", "Czepek", false))

        val sent = checklistsText.itemsToSend(items)

        assertThat(sent.getJSONObject("a").toString()).isEqualTo("""{"checked":true}""")
        assertThat(sent.getJSONObject("b").getString("text")).isEqualTo("Czepek")
        assertThat(sent.length()).isEqualTo(2)
    }

    @Test
    fun readsListsFromTheComputer() {
        val items = """[{"id":"board","text":"Deska","checked":false}]"""
        val list = """{"id":"shopping","name":"Zakupy","kind":"ONE_TIME","items":$items}"""

        assertThat(checklistsReader.answerOf(DatabaseReply(200, """{"status":"connected","lists":[$list]}""")))
            .isEqualTo(ChecklistsAnswer(AgendaStatus.RECEIVED, listOf(samples.shopping)))
    }

    @Test
    fun tellsWhyThereAreNoLists() {
        val replies = listOf(
            null,
            DatabaseReply(404, ""),
            DatabaseReply(500, ""),
            DatabaseReply(200, "{"),
            DatabaseReply(200, """{"status":"disconnected"}"""),
            DatabaseReply(200, """{"status":"connected","lists":[{"id":"n","name":"t","kind":"X","items":[]}]}"""),
        )

        assertThat(replies.map { reply -> checklistsReader.answerOf(reply).status }).containsExactly(
            AgendaStatus.NOT_RECEIVED,
            AgendaStatus.OLD_ORGANIZER,
            AgendaStatus.NOT_RECEIVED,
            AgendaStatus.NOT_RECEIVED,
            AgendaStatus.DISCONNECTED,
            AgendaStatus.NOT_RECEIVED,
        )
    }
}
