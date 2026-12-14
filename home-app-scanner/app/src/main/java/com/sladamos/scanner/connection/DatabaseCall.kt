package com.sladamos.scanner.connection

import org.json.JSONObject

class DatabaseCall(val function: String, val arguments: JSONObject, val timeoutMillis: Int)
