package com.sladamos.scanner

class ScannerTools(
    val pairingCodeReader: PairingCodeReader,
    val isbnBarcode: IsbnBarcode,
    val scanRelay: ScanRelay,
    val scanFeedback: ScanFeedback,
    val barcodeSightings: BarcodeSightings,
    val barcodeConfirmations: BarcodeConfirmations,
    val coverTools: CoverTools,
)
