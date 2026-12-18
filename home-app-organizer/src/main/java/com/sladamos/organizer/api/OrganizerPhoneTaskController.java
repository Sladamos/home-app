package com.sladamos.organizer.api;

import com.sladamos.organizer.application.phone.OrganizerPhoneTaskService;
import com.sladamos.organizer.application.phone.PhoneTaskView;
import com.sladamos.organizer.domain.phone.PhoneTaskId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/phone-tasks", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer phone tasks")
public class OrganizerPhoneTaskController {

    private final OrganizerPhoneTaskService organizerPhoneTaskService;

    public OrganizerPhoneTaskController(OrganizerPhoneTaskService organizerPhoneTaskService) {
        this.organizerPhoneTaskService = organizerPhoneTaskService;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Sentences written on a phone and not approved yet, oldest first")
    public List<PhoneTaskView> organizerPhoneTasks() {
        return organizerPhoneTaskService.waiting();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The sentence does not wait any more")
    public void deleteOrganizerPhoneTask(@PathVariable UUID id) {
        PhoneTaskId phoneTaskId = new PhoneTaskId(id);
        organizerPhoneTaskService.remove(phoneTaskId);
    }
}
