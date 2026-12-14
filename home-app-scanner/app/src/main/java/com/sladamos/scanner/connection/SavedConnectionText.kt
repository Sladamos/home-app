package com.sladamos.scanner.connection

import org.json.JSONException
import org.json.JSONObject

class SavedConnectionText {

    fun textOf(savedConnection: SavedConnection): String {
        val phoneConnection = savedConnection.phoneConnection
        return JSONObject()
            .put("url", phoneConnection.projectUrl)
            .put("key", phoneConnection.publishableKey)
            .put("phoneId", phoneConnection.phoneId)
            .put("phoneKey", phoneConnection.phoneKey)
            .put("number", savedConnection.waitingNumber ?: JSONObject.NULL)
            .toString()
    }

    fun read(text: String): SavedConnection? {
        return try {
            val values = JSONObject(text)
            val phoneConnection = PhoneConnection(
                values.getString("url"),
                values.getString("key"),
                values.getString("phoneId"),
                values.getString("phoneKey"),
            )
            SavedConnection(phoneConnection, if (values.isNull("number")) null else values.getString("number"))
        } catch (unreadable: JSONException) {
            null
        }
    }
}
