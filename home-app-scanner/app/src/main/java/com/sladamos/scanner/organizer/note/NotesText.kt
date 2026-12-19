package com.sladamos.scanner.organizer.note

import java.time.DateTimeException
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class NotesText {

    fun textOfKnown(knownNotes: KnownNotes): String {
        return JSONObject()
            .put("url", knownNotes.projectUrl)
            .put("notes", JSONArray(knownNotes.stickyNotes.map { stickyNote -> valuesOf(stickyNote) }))
            .toString()
    }

    fun readKnown(text: String): KnownNotes? {
        return readable {
            val values = JSONObject(text)
            KnownNotes(values.getString("url"), notesIn(values.getJSONArray("notes")))
        }
    }

    fun textOfChanges(noteChanges: List<NoteChange>): String {
        return JSONArray(noteChanges.map { noteChange -> valuesOf(noteChange) }).toString()
    }

    fun readChanges(text: String): List<NoteChange> {
        return readable { objectsIn(JSONArray(text)).map { values -> changeOf(values) } }.orEmpty()
    }

    fun textOfDraft(noteDraft: NoteDraft): String {
        return JSONObject()
            .put("opened", noteDraft.opened?.let { opened -> valuesOf(opened) })
            .put("text", noteDraft.text)
            .put("colour", noteDraft.colour.name)
            .toString()
    }

    fun readDraft(text: String): NoteDraft? {
        return readable {
            val values = JSONObject(text)
            val opened = values.optJSONObject("opened")?.let { opened -> noteOf(opened) }
            NoteDraft(opened, values.getString("text"), NoteColour.valueOf(values.getString("colour")))
        }
    }

    fun notesIn(array: JSONArray): List<StickyNote> = objectsIn(array).map { values -> noteOf(values) }

    private fun valuesOf(noteChange: NoteChange): JSONObject {
        return JSONObject()
            .put("url", noteChange.projectUrl)
            .put("kind", noteChange.kind.name)
            .put("note", valuesOf(noteChange.stickyNote))
            .put("seen", noteChange.seenText)
            .put("day", noteChange.changedOn.toString())
    }

    private fun changeOf(values: JSONObject): NoteChange {
        return NoteChange(
            values.getString("url"),
            NoteChangeKind.valueOf(values.getString("kind")),
            noteOf(values.getJSONObject("note")),
            if (values.isNull("seen")) null else values.getString("seen"),
            LocalDate.parse(values.getString("day")),
        )
    }

    private fun valuesOf(stickyNote: StickyNote): JSONObject {
        return JSONObject()
            .put("id", stickyNote.id)
            .put("text", stickyNote.text)
            .put("colour", stickyNote.colour.name)
    }

    private fun noteOf(values: JSONObject): StickyNote {
        val colour = NoteColour.valueOf(values.getString("colour"))
        return StickyNote(values.getString("id"), values.getString("text"), colour)
    }

    private fun objectsIn(array: JSONArray): List<JSONObject> {
        return (0 until array.length()).map { index -> array.getJSONObject(index) }
    }

    private fun <T> readable(reading: () -> T): T? {
        return try {
            reading()
        } catch (unreadable: JSONException) {
            null
        } catch (wrongValue: IllegalArgumentException) {
            null
        } catch (wrongDate: DateTimeException) {
            null
        }
    }
}
