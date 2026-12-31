package com.sladamos.core.guest.application;

import com.sladamos.core.HomeAppModule;
import com.sladamos.core.ModuleDescription;
import com.sladamos.core.ShareableModule;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class GuestService {

    private static final String LOGIN_PREFIX = "homeapp_guest_";

    private static final int LOGIN_DIGITS = 12;

    private final GuestRepository guestRepository;
    private final GuestLogins guestLogins;
    private final GuestCodes guestCodes;
    private final Map<String, String> sharedRoles;
    private final List<ShareableModuleView> shareableModules;

    public GuestService(
            GuestRepository guestRepository,
            GuestLogins guestLogins,
            GuestCodes guestCodes,
            List<ShareableModule> shareableModules,
            List<HomeAppModule> homeAppModules) {
        this.guestRepository = guestRepository;
        this.guestLogins = guestLogins;
        this.guestCodes = guestCodes;
        this.sharedRoles = shareableModules.stream()
                .collect(Collectors.toMap(ShareableModule::moduleId, ShareableModule::sharedRole));
        Map<String, ModuleDescription> descriptions = homeAppModules.stream()
                .map(HomeAppModule::description)
                .collect(Collectors.toMap(ModuleDescription::id, Function.identity()));
        this.shareableModules = sharedRoles.keySet().stream()
                .filter(descriptions::containsKey)
                .map(moduleId -> new ShareableModuleView(
                        moduleId, descriptions.get(moduleId).names()))
                .sorted(Comparator.comparing(ShareableModuleView::id))
                .toList();
    }

    public GuestsView guests() {
        if (!guestLogins.isAvailable()) {
            return new GuestsView(false, null, shareableModules, List.of());
        }
        String hostName = guestRepository.hostName().map(GuestName::value).orElse(null);
        List<GuestView> guests =
                guestRepository.all().stream().map(this::viewOf).toList();
        return new GuestsView(true, hostName, shareableModules, guests);
    }

    public GuestsView put(PutGuestCommand command) {
        requireAvailable();
        if (guestRepository.find(command.id()).isPresent()) {
            return guests();
        }
        if (guestRepository.hostName().isEmpty()) {
            throw new GuestRuleViolationException("guests.hostName");
        }
        Set<String> modules = checkedModules(command.modules());
        String login = loginOf(command.id());
        guestLogins.open(login);
        modules.forEach(moduleId -> guestLogins.share(login, sharedRoles.get(moduleId)));
        guestRepository.save(new Guest(command.id(), command.name(), login, false, modules));
        return guests();
    }

    public GuestsView change(ChangeGuestCommand command) {
        requireAvailable();
        Guest guest = existing(command.id());
        Guest renamed = command.name().map(guest::renamed).orElse(guest);
        Guest shared =
                command.modules().map(modules -> reshare(renamed, modules)).orElse(renamed);
        Guest changed =
                command.blocked().map(blocked -> reblock(shared, blocked)).orElse(shared);
        guestRepository.save(changed);
        return guests();
    }

    public GuestCodeView newCode(UUID guestId) {
        requireAvailable();
        Guest guest = existing(guestId);
        GuestName hostName =
                guestRepository.hostName().orElseThrow(() -> new GuestRuleViolationException("guests.hostName"));
        String password = guestLogins.newPassword(guest.login());
        GuestAddress address = guestLogins.addressOf(guest.login(), password);
        String code = guestCodes.write(new GuestCode(address, hostName.value()));
        return new GuestCodeView(code);
    }

    public GuestsView remove(UUID guestId) {
        requireAvailable();
        Optional<Guest> guest = guestRepository.find(guestId);
        guest.ifPresent(found -> {
            guestLogins.close(found.login());
            guestRepository.remove(found.id());
        });
        return guests();
    }

    public GuestsView nameHost(GuestName name) {
        requireAvailable();
        guestRepository.nameHost(name);
        return guests();
    }

    private Guest reshare(Guest guest, Set<String> wanted) {
        Set<String> modules = checkedModules(wanted);
        Set<String> taken = new HashSet<>(guest.modules());
        taken.removeAll(modules);
        Set<String> given = new HashSet<>(modules);
        given.removeAll(guest.modules());
        taken.forEach(moduleId -> guestLogins.unshare(guest.login(), sharedRoles.get(moduleId)));
        given.forEach(moduleId -> guestLogins.share(guest.login(), sharedRoles.get(moduleId)));
        return guest.sharing(modules);
    }

    private Guest reblock(Guest guest, boolean blocked) {
        if (blocked == guest.blocked()) {
            return guest;
        }
        if (blocked) {
            guestLogins.block(guest.login());
        } else {
            guestLogins.unblock(guest.login());
        }
        return guest.blocked(blocked);
    }

    private Set<String> checkedModules(Set<String> modules) {
        if (!sharedRoles.keySet().containsAll(modules)) {
            throw new GuestRuleViolationException("guests.module");
        }
        return Set.copyOf(modules);
    }

    private Guest existing(UUID guestId) {
        return guestRepository.find(guestId).orElseThrow(() -> new GuestNotFoundException(guestId));
    }

    private void requireAvailable() {
        if (!guestLogins.isAvailable()) {
            throw new GuestRuleViolationException("guests.unavailable");
        }
    }

    private GuestView viewOf(Guest guest) {
        List<String> modules = guest.modules().stream().sorted().toList();
        return new GuestView(guest.id(), guest.name().value(), guest.blocked(), modules);
    }

    private String loginOf(UUID guestId) {
        String digits = guestId.toString().replace("-", "").substring(0, LOGIN_DIGITS);
        return LOGIN_PREFIX + digits;
    }
}
