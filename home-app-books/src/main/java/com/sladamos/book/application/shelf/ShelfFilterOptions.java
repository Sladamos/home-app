package com.sladamos.book.application.shelf;

import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.PaletteColor;
import java.util.List;

public record ShelfFilterOptions(List<PaletteColor> colors, List<Binding> bindings, List<String> languages) {}
