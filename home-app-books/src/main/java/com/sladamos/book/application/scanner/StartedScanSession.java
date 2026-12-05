package com.sladamos.book.application.scanner;

import java.time.Instant;

public record StartedScanSession(byte[] pairingCodePng, Instant expiresAt) {}
