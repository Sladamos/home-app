package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

public record ManualLink(String value) {

    public static final int MAX_LENGTH = 2000;

    private static final Set<String> WEB_SCHEMES = Set.of("http", "https");
    private static final String PDF_ENDING = ".pdf";

    public ManualLink {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH || !isWebAddress(value)) {
            throw new InvalidOrganizerValueException("organizer.validation.manualLink");
        }
    }

    public URI address() {
        return URI.create(value);
    }

    public ManualName fileName() {
        URI address = address();
        String path = address.getPath();
        String lastSegment = path.substring(path.lastIndexOf('/') + 1).strip();
        String name = lastSegment.isEmpty() ? address.getHost() : lastSegment;
        boolean pdf = name.toLowerCase(Locale.ROOT).endsWith(PDF_ENDING);
        String fullName = pdf ? name : name + PDF_ENDING;
        boolean fits = fullName.length() <= ManualName.MAX_LENGTH;
        return new ManualName(fits ? fullName : address.getHost() + PDF_ENDING);
    }

    private boolean isWebAddress(String link) {
        try {
            URI address = new URI(link);
            return address.getScheme() != null
                    && WEB_SCHEMES.contains(address.getScheme().toLowerCase(Locale.ROOT))
                    && address.getHost() != null;
        } catch (URISyntaxException exception) {
            return false;
        }
    }
}
