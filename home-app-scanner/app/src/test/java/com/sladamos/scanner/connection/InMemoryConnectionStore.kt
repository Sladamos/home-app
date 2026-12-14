package com.sladamos.scanner.connection

class InMemoryConnectionStore(var savedConnection: SavedConnection?) : ConnectionStore {

    override fun read(): SavedConnection? = savedConnection

    override fun save(savedConnection: SavedConnection) {
        this.savedConnection = savedConnection
    }

    override fun forget() {
        savedConnection = null
    }
}
