package com.sladamos.book.application.copy;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.copy.CopyState;

public record ChangeBookCopyCommand(BookId bookId, CopyState copy) {}
