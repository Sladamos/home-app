package com.sladamos.scanner.organizer

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class QueuedOperationsText {

    fun textOf(queuedOperations: List<QueuedOperation>): String {
        return JSONArray(queuedOperations.map { queuedOperation -> valuesOf(queuedOperation) }).toString()
    }

    fun read(text: String): List<QueuedOperation> {
        return try {
            val values = JSONArray(text)
            (0 until values.length()).map { index -> operationOf(values.getJSONObject(index)) }
        } catch (unreadable: JSONException) {
            emptyList()
        }
    }

    private fun valuesOf(queuedOperation: QueuedOperation): JSONObject {
        val taskOperation = queuedOperation.taskOperation
        val arguments = JSONObject()
        taskOperation.arguments.forEach { (name, value) -> arguments.put(name, value ?: JSONObject.NULL) }
        return JSONObject()
            .put("url", queuedOperation.projectUrl)
            .put("function", taskOperation.function)
            .put("arguments", arguments)
    }

    private fun operationOf(values: JSONObject): QueuedOperation {
        val arguments = values.getJSONObject("arguments")
        val argumentsByName = arguments.keys().asSequence().associateWith { name ->
            if (arguments.isNull(name)) null else arguments.get(name)
        }
        val taskOperation = TaskOperation(values.getString("function"), argumentsByName)
        return QueuedOperation(values.getString("url"), taskOperation)
    }
}
