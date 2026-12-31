package com.sladamos.trips.api;

import com.sladamos.trips.application.trash.TrashedView;
import com.sladamos.trips.application.trash.TripsTrashService;
import com.sladamos.trips.domain.trash.TrashItem;
import com.sladamos.trips.domain.trash.TrashKind;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/trips/trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trips trash")
public class TripsTrashController {

    private final TripsTrashService tripsTrashService;

    public TripsTrashController(TripsTrashService tripsTrashService) {
        this.tripsTrashService = tripsTrashService;
    }

    @GetMapping
    public List<TrashedView> tripsTrash() {
        return tripsTrashService.all();
    }

    @PutMapping("/{kind}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "It waits in the trash for 30 days; a trip takes its parts along")
    public void putInTripsTrash(@PathVariable TrashKind kind, @PathVariable UUID id) {
        tripsTrashService.moveToTrash(new TrashItem(kind, id));
    }

    @DeleteMapping("/{kind}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "It is back")
    @ApiResponse(responseCode = "404", description = "It is not in the trash")
    public void restoreFromTripsTrash(@PathVariable TrashKind kind, @PathVariable UUID id) {
        tripsTrashService.restore(new TrashItem(kind, id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Nothing from the trash exists any more")
    @ApiResponse(responseCode = "422", description = "Only the owner of the trips empties the trash")
    public void emptyTripsTrash() {
        tripsTrashService.empty();
    }
}
