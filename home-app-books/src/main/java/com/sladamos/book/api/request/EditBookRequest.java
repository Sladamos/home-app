package com.sladamos.book.api.request;

import java.util.List;

public record EditBookRequest(String title, List<String> authors, DetailsRequest details) {}
