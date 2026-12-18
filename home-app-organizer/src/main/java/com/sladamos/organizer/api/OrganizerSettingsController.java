package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutReminderSettingsRequest;
import com.sladamos.organizer.application.reminder.ChangeReminderSettingsCommand;
import com.sladamos.organizer.application.reminder.OrganizerSettingsService;
import com.sladamos.organizer.application.reminder.ReminderSettingsView;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/settings", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer settings")
public class OrganizerSettingsController {

    private final OrganizerSettingsService organizerSettingsService;
    private final OrganizerSettingsRequestMapper organizerSettingsRequestMapper;

    public OrganizerSettingsController(
            OrganizerSettingsService organizerSettingsService,
            OrganizerSettingsRequestMapper organizerSettingsRequestMapper) {
        this.organizerSettingsService = organizerSettingsService;
        this.organizerSettingsRequestMapper = organizerSettingsRequestMapper;
    }

    @GetMapping
    public ReminderSettingsView organizerSettings() {
        return organizerSettingsService.current();
    }

    @PutMapping
    @ApiResponse(responseCode = "200", description = "Reminders come at the sent hour, as Windows notifications or not")
    public ReminderSettingsView putOrganizerSettings(@RequestBody PutReminderSettingsRequest request) {
        ChangeReminderSettingsCommand command = organizerSettingsRequestMapper.changeReminderSettingsCommand(request);
        organizerSettingsService.change(command);
        return organizerSettingsService.current();
    }
}
