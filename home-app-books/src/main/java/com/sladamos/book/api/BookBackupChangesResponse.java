package com.sladamos.book.api;

import java.util.List;

public record BookBackupChangesResponse(int newBooks, boolean replacesCovers, List<ChangedBookResponse> changedBooks) {}
