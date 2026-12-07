package com.sladamos.core.clienterror;

public record ClientErrorRequest(String message, String stack, String page) {}
