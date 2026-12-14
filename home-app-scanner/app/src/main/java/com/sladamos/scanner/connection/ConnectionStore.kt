package com.sladamos.scanner.connection

interface ConnectionStore {

    fun read(): SavedConnection?

    fun save(savedConnection: SavedConnection)

    fun forget()
}
