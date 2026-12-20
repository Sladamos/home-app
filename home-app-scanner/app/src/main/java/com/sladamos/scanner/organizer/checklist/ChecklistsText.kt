package com.sladamos.scanner.organizer.checklist

import java.time.DateTimeException
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class ChecklistsText {

    fun textOfKnown(knownChecklists: KnownChecklists): String {
        return JSONObject()
            .put("url", knownChecklists.projectUrl)
            .put("lists", JSONArray(knownChecklists.checklists.map { checklist -> valuesOf(checklist) }))
            .toString()
    }

    fun readKnown(text: String): KnownChecklists? {
        return readable {
            val values = JSONObject(text)
            KnownChecklists(values.getString("url"), checklistsIn(values.getJSONArray("lists")))
        }
    }

    fun textOfChanges(checklistChanges: List<ChecklistChange>): String {
        return JSONArray(checklistChanges.map { checklistChange -> valuesOf(checklistChange) }).toString()
    }

    fun readChanges(text: String): List<ChecklistChange> {
        return readable { objectsIn(JSONArray(text)).map { values -> changeOf(values) } }.orEmpty()
    }

    fun checklistsIn(array: JSONArray): List<Checklist> = objectsIn(array).map { values -> checklistOf(values) }

    fun itemsToSend(items: List<ChecklistItemChange>): JSONObject {
        return items.fold(JSONObject()) { values, itemChange ->
            val change = JSONObject().put("text", itemChange.text).put("checked", itemChange.checked)
            values.put(itemChange.id, change)
        }
    }

    private fun valuesOf(checklist: Checklist): JSONObject {
        val items = checklist.items.map { checklistItem ->
            JSONObject()
                .put("id", checklistItem.id)
                .put("text", checklistItem.text)
                .put("checked", checklistItem.checked)
        }
        return JSONObject()
            .put("id", checklist.id)
            .put("name", checklist.name)
            .put("kind", checklist.kind.name)
            .put("items", JSONArray(items))
    }

    private fun checklistOf(values: JSONObject): Checklist {
        val items = objectsIn(values.getJSONArray("items")).map { item ->
            ChecklistItem(item.getString("id"), item.getString("text"), item.getBoolean("checked"))
        }
        val kind = ChecklistKind.valueOf(values.getString("kind"))
        return Checklist(values.getString("id"), values.getString("name"), kind, items)
    }

    private fun valuesOf(checklistChange: ChecklistChange): JSONObject {
        val items = checklistChange.items.map { itemChange ->
            JSONObject()
                .put("id", itemChange.id)
                .put("text", itemChange.text)
                .put("checked", itemChange.checked)
        }
        return JSONObject()
            .put("url", checklistChange.projectUrl)
            .put("kind", checklistChange.kind.name)
            .put("list", checklistChange.checklistId)
            .put("items", JSONArray(items))
            .put("day", checklistChange.changedOn.toString())
    }

    private fun changeOf(values: JSONObject): ChecklistChange {
        val items = objectsIn(values.getJSONArray("items")).map { item ->
            val text = if (item.isNull("text")) null else item.getString("text")
            ChecklistItemChange(item.getString("id"), text, item.getBoolean("checked"))
        }
        return ChecklistChange(
            values.getString("url"),
            ChecklistChangeKind.valueOf(values.getString("kind")),
            values.getString("list"),
            items,
            LocalDate.parse(values.getString("day")),
        )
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
