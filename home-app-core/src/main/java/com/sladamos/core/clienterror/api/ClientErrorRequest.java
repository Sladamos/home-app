package com.sladamos.core.clienterror.api;

public record ClientErrorRequest(String message, String stack, String page) {}
