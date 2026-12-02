package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.domain.details.CoverColor;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class HexCoverColorTranslation {

    private static final Map<String, CoverColor> FORMER_PALETTE = Map.of(
            "#6d28d9", CoverColor.PURPLE,
            "#7e2a5a", CoverColor.FUCHSIA,
            "#8b1e2d", CoverColor.RED,
            "#b4532a", CoverColor.ORANGE,
            "#b8891a", CoverColor.GOLD,
            "#1f5f4a", CoverColor.DARK_GREEN,
            "#1d5e78", CoverColor.TURQUOISE,
            "#253a7a", CoverColor.DARK_BLUE,
            "#2f3240", CoverColor.BLACK,
            "#8a7556", CoverColor.BROWN);

    public List<CoverColor> colorsOf(String hexColor) {
        String key = hexColor == null ? "" : hexColor.strip().toLowerCase(Locale.ROOT);
        CoverColor color = FORMER_PALETTE.getOrDefault(key, CoverColor.PURPLE);
        return List.of(color);
    }
}
