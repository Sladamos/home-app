package com.sladamos.book.application.scanner;

import java.util.List;

public record PhoneCoversView(List<NewCover> forShelvedBooks, boolean forBook) {}
