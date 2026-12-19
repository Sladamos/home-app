package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.application.backup.BackedUpNotePicture;
import com.sladamos.organizer.domain.equipment.PhotoContent;
import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.page.NotePictureId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ZippedNotePictures {

    private static final String PICTURES = "note-pictures/";

    public Map<String, byte[]> entriesOf(List<BackedUpNotePicture> pictures) {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        pictures.forEach(
                picture -> entries.put(nameOf(picture.id()), picture.content().bytes()));
        return entries;
    }

    public List<BackedUpNotePicture> picturesFrom(Map<String, byte[]> entries, List<NotePicture> pictures) {
        return pictures.stream()
                .map(NotePicture::id)
                .filter(id -> entries.containsKey(nameOf(id)))
                .map(id -> new BackedUpNotePicture(id, new PhotoContent(entries.get(nameOf(id)))))
                .toList();
    }

    private String nameOf(NotePictureId id) {
        return PICTURES + id.value() + ".jpg";
    }
}
