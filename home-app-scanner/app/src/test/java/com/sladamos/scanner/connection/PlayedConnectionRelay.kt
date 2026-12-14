package com.sladamos.scanner.connection

class PlayedConnectionRelay : ConnectionRelay {

    var claimAnswer = ClaimAnswer(ClaimStatus.WAITING, "4821")
    var phoneStatus = PhoneStatus.WAITING
    val claims = mutableListOf<PhoneConnection>()
    val disconnected = mutableListOf<PhoneConnection>()

    override fun claim(phonePairingCode: PhonePairingCode, phoneConnection: PhoneConnection): ClaimAnswer {
        claims += phoneConnection
        return claimAnswer
    }

    override fun statusOf(phoneConnection: PhoneConnection): PhoneStatus = phoneStatus

    override fun disconnect(phoneConnection: PhoneConnection) {
        disconnected += phoneConnection
    }
}
