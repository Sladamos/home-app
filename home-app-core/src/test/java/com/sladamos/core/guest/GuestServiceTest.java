package com.sladamos.core.guest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.HomeAppModule;
import com.sladamos.core.ModuleDescription;
import com.sladamos.core.ModuleLook;
import com.sladamos.core.ModuleNames;
import com.sladamos.core.ShareableModule;
import com.sladamos.core.SharedGuest;
import com.sladamos.core.guest.application.ChangeGuestCommand;
import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.GuestName;
import com.sladamos.core.guest.application.GuestNotFoundException;
import com.sladamos.core.guest.application.GuestRuleViolationException;
import com.sladamos.core.guest.application.GuestService;
import com.sladamos.core.guest.application.GuestView;
import com.sladamos.core.guest.application.GuestsView;
import com.sladamos.core.guest.application.PutGuestCommand;
import com.sladamos.core.guest.application.SharedGuestService;
import com.sladamos.core.guest.infrastructure.EncodedGuestCodes;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class GuestServiceTest {

    private static final UUID OLA = UUID.fromString("0b1e2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d");

    private static final String OLA_LOGIN = "homeapp_guest_0b1e2c3d4e5f";

    private final RecordedGuestLogins guestLogins = new RecordedGuestLogins(true);

    private final RememberedGuests guestRepository = new RememberedGuests();

    private final EncodedGuestCodes guestCodes =
            new EncodedGuestCodes(JsonMapper.builder().build());

    private final List<ShareableModule> shareableModules = List.of(shared("trips"), shared("flat"));

    private final List<HomeAppModule> homeAppModules = List.of(
            module("trips", "Wycieczki", "Trips"),
            module("flat", "Mieszkanie", "Flat"),
            module("books", "Książki", "Books"));

    private final GuestService guestService =
            new GuestService(guestRepository, guestLogins, guestCodes, shareableModules, homeAppModules);

    @Test
    void tellsThatGuestsNeedTheCloudDatabase() {
        RecordedGuestLogins localLogins = new RecordedGuestLogins(false);
        GuestService localGuests =
                new GuestService(guestRepository, localLogins, guestCodes, shareableModules, homeAppModules);

        GuestsView view = localGuests.guests();

        assertThat(view.available()).isFalse();
        assertThat(view.guests()).isEmpty();
        assertThatThrownBy(() -> localGuests.put(olaWith("trips")))
                .isInstanceOf(GuestRuleViolationException.class)
                .hasMessage("guests.unavailable");
    }

    @Test
    void offersOnlyTheModulesThatCanBeShared() {
        GuestsView view = guestService.guests();

        assertThat(view.modules())
                .extracting(module -> module.id() + " " + module.names().pl())
                .containsExactly("flat Mieszkanie", "trips Wycieczki");
    }

    @Test
    void aGuestNeedsTheNameOfTheHostFirst() {
        assertThatThrownBy(() -> guestService.put(olaWith("trips")))
                .isInstanceOf(GuestRuleViolationException.class)
                .hasMessage("guests.hostName");
        assertThat(guestLogins.logins()).isEmpty();
    }

    @Test
    void addingAGuestOpensALoginThatReachesOnlyTheChosenModules() {
        guestService.nameHost(new GuestName("Adam"));

        GuestsView view = guestService.put(olaWith("trips"));

        assertThat(view.guests()).containsExactly(new GuestView(OLA, "Ola", false, List.of("trips")));
        assertThat(guestLogins.canLogIn(OLA_LOGIN)).isTrue();
        assertThat(guestLogins.rolesOf(OLA_LOGIN)).containsExactly("trips_shared");
    }

    @Test
    void puttingTheSameGuestAgainChangesNothing() {
        guestService.nameHost(new GuestName("Adam"));
        guestService.put(olaWith("trips"));

        GuestsView view = guestService.put(olaWith("trips", "flat"));

        assertThat(view.guests()).containsExactly(new GuestView(OLA, "Ola", false, List.of("trips")));
        assertThat(guestLogins.madePasswords()).isEqualTo(1);
    }

    @Test
    void refusesAModuleThatCannotBeShared() {
        guestService.nameHost(new GuestName("Adam"));

        assertThatThrownBy(() -> guestService.put(olaWith("books")))
                .isInstanceOf(GuestRuleViolationException.class)
                .hasMessage("guests.module");
        assertThat(guestLogins.logins()).isEmpty();
    }

    @Test
    void theCodeCarriesAFreshPasswordAndTheNameOfTheHost() {
        guestService.nameHost(new GuestName("Adam"));
        guestService.put(olaWith("trips"));

        GuestCode first = guestCodes.read(guestService.newCode(OLA).code());
        GuestCode second = guestCodes.read(guestService.newCode(OLA).code());

        assertThat(first.hostName()).isEqualTo("Adam");
        assertThat(first.address().user()).isEqualTo(OLA_LOGIN + ".project");
        assertThat(second.address().password()).isNotEqualTo(first.address().password());
        assertThat(guestLogins.passwordOf(OLA_LOGIN)).contains(second.address().password());
    }

    @Test
    void blockingKeepsTheCodeAndUnblockingLetsItInAgain() {
        guestService.nameHost(new GuestName("Adam"));
        guestService.put(olaWith("trips"));
        String password =
                guestCodes.read(guestService.newCode(OLA).code()).address().password();

        GuestsView blocked = guestService.change(blocking(true));
        boolean whileBlocked = guestLogins.canLogIn(OLA_LOGIN);
        guestService.change(blocking(false));

        assertThat(blocked.guests()).extracting(GuestView::blocked).containsExactly(true);
        assertThat(whileBlocked).isFalse();
        assertThat(guestLogins.canLogIn(OLA_LOGIN)).isTrue();
        assertThat(guestLogins.passwordOf(OLA_LOGIN)).contains(password);
    }

    @Test
    void aNewCodeForABlockedGuestKeepsTheGuestBlocked() {
        guestService.nameHost(new GuestName("Adam"));
        guestService.put(olaWith("trips"));
        guestService.change(blocking(true));

        guestService.newCode(OLA);

        assertThat(guestLogins.canLogIn(OLA_LOGIN)).isFalse();
    }

    @Test
    void changingTheModulesGivesAndTakesTheirRights() {
        guestService.nameHost(new GuestName("Adam"));
        guestService.put(olaWith("trips"));

        GuestsView view = guestService.change(
                new ChangeGuestCommand(OLA, Optional.empty(), Optional.of(Set.of("flat")), Optional.empty()));

        assertThat(view.guests()).extracting(GuestView::modules).containsExactly(List.of("flat"));
        assertThat(guestLogins.rolesOf(OLA_LOGIN)).containsExactly("flat_shared");
    }

    @Test
    void renamingKeepsTheLogin() {
        guestService.nameHost(new GuestName("Adam"));
        guestService.put(olaWith("trips"));

        GuestsView view = guestService.change(new ChangeGuestCommand(
                OLA, Optional.of(new GuestName("Aleksandra")), Optional.empty(), Optional.empty()));

        assertThat(view.guests()).extracting(GuestView::name).containsExactly("Aleksandra");
        assertThat(guestLogins.canLogIn(OLA_LOGIN)).isTrue();
        assertThat(guestLogins.madePasswords()).isEqualTo(1);
    }

    @Test
    void removingAGuestClosesTheLogin() {
        guestService.nameHost(new GuestName("Adam"));
        guestService.put(olaWith("trips"));

        GuestsView view = guestService.remove(OLA);
        GuestsView again = guestService.remove(OLA);

        assertThat(view.guests()).isEmpty();
        assertThat(again.guests()).isEmpty();
        assertThat(guestLogins.logins()).isEmpty();
    }

    @Test
    void anUnknownGuestCannotBeChanged() {
        assertThatThrownBy(() -> guestService.change(blocking(true))).isInstanceOf(GuestNotFoundException.class);
        assertThatThrownBy(() -> guestService.newCode(OLA)).isInstanceOf(GuestNotFoundException.class);
    }

    @Test
    void aModuleLearnsWhoItIsSharedWith() {
        guestService.nameHost(new GuestName("Adam"));
        guestService.put(olaWith("trips"));
        UUID kasia = UUID.randomUUID();
        guestService.put(new PutGuestCommand(kasia, new GuestName("Kasia"), Set.of("flat")));
        guestService.change(blocking(true));
        SharedGuestService sharedGuestService = new SharedGuestService(guestRepository, guestLogins);

        List<SharedGuest> tripGuests = sharedGuestService.guestsOf("trips");

        assertThat(sharedGuestService.hostName()).contains("Adam");
        assertThat(tripGuests).containsExactly(new SharedGuest(OLA, "Ola", OLA_LOGIN));
    }

    @Test
    void aModuleOfALocalDatabaseHasNoGuests() {
        SharedGuestService sharedGuestService = new SharedGuestService(guestRepository, new RecordedGuestLogins(false));

        assertThat(sharedGuestService.guestsOf("trips")).isEmpty();
        assertThat(sharedGuestService.hostName()).isEmpty();
    }

    private PutGuestCommand olaWith(String... modules) {
        return new PutGuestCommand(OLA, new GuestName("Ola"), Set.of(modules));
    }

    private ChangeGuestCommand blocking(boolean blocked) {
        return new ChangeGuestCommand(OLA, Optional.empty(), Optional.empty(), Optional.of(blocked));
    }

    private ShareableModule shared(String moduleId) {
        return new ShareableModule() {
            @Override
            public String moduleId() {
                return moduleId;
            }

            @Override
            public String sharedRole() {
                return moduleId + "_shared";
            }
        };
    }

    private HomeAppModule module(String moduleId, String polish, String english) {
        ModuleDescription description =
                new ModuleDescription(moduleId, new ModuleLook("home", "blue"), new ModuleNames(polish, english));
        return () -> description;
    }
}
