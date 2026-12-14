package com.sladamos.scanner.connection

interface ConnectionRelay {

    fun claim(phonePairingCode: PhonePairingCode, phoneConnection: PhoneConnection): ClaimAnswer

    fun statusOf(phoneConnection: PhoneConnection): PhoneStatus

    fun disconnect(phoneConnection: PhoneConnection)
}
