package com.sladamos.scanner.organizer

import org.json.JSONArray
import org.json.JSONObject

/** Compares JSON values regardless of the order of keys. */
class SameJson {

    fun same(first: Any?, second: Any?): Boolean {
        return when {
            first is JSONObject && second is JSONObject -> sameObjects(first, second)
            first is JSONArray && second is JSONArray ->
                first.length() == second.length() && (0 until first.length()).all { index -> same(first.get(index), second.get(index)) }
            first is Number && second is Number -> first.toDouble() == second.toDouble()
            else -> first == second
        }
    }

    private fun sameObjects(first: JSONObject, second: JSONObject): Boolean {
        val firstKeys = first.keys().asSequence().toSet()
        val secondKeys = second.keys().asSequence().toSet()
        return firstKeys == secondKeys && firstKeys.all { key -> same(first.get(key), second.get(key)) }
    }
}
