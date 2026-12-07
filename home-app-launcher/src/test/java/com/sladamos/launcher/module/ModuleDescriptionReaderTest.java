package com.sladamos.launcher.module;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.update.AppVersion;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ModuleDescriptionReaderTest {

    private final ModuleDescriptionReader moduleDescriptionReader = new ModuleDescriptionReader();

    @Test
    void readsACompleteDescription() {
        String text =
                """
                id=finance
                version=2.1.0
                requires-core=2.0.0
                name.pl=Finanse
                name.en=Finance
                """;

        Optional<ModuleDescription> description = moduleDescriptionReader.read(text);

        assertThat(description)
                .contains(new ModuleDescription(
                        "finance",
                        new AppVersion(2, 1, 0),
                        new AppVersion(2, 0, 0),
                        new ModuleNames("Finanse", "Finance")));
    }

    @Test
    void namesTheModuleByItsIdWhenNamesAreMissing() {
        Optional<ModuleDescription> description =
                moduleDescriptionReader.read("id=finance\nversion=2.1.0\nrequires-core=2.0.0\n");

        assertThat(description).map(ModuleDescription::names).contains(new ModuleNames("finance", "finance"));
    }

    @Test
    void readsPolishLettersWrittenInUtf8() {
        Optional<ModuleDescription> description = moduleDescriptionReader.read(
                "id=garden\nversion=1.0.0\nrequires-core=2.0.0\nname.pl=Ogród i zwierzęta\n");

        assertThat(description)
                .map(ModuleDescription::names)
                .map(ModuleNames::pl)
                .contains("Ogród i zwierzęta");
    }

    @Test
    void rejectsADescriptionWithoutAnId() {
        assertThat(moduleDescriptionReader.read("version=2.1.0\nrequires-core=2.0.0\n"))
                .isEmpty();
    }

    @Test
    void rejectsAnIdThatCouldEscapeTheModulesFolder() {
        assertThat(moduleDescriptionReader.read("id=../books\nversion=2.1.0\nrequires-core=2.0.0\n"))
                .isEmpty();
    }

    @Test
    void rejectsADescriptionWithoutAVersion() {
        assertThat(moduleDescriptionReader.read("id=finance\nrequires-core=2.0.0\n"))
                .isEmpty();
    }

    @Test
    void rejectsADescriptionWithoutTheRequiredCore() {
        assertThat(moduleDescriptionReader.read("id=finance\nversion=2.1.0\n")).isEmpty();
    }

    @Test
    void rejectsAnEmptyDescription() {
        assertThat(moduleDescriptionReader.read("")).isEmpty();
    }

    @Test
    void tellsWhetherTheModuleWorksWithTheCore() {
        ModuleDescription description = new ModuleDescription(
                "finance", new AppVersion(2, 1, 0), new AppVersion(2, 1, 0), new ModuleNames("Finanse", "Finance"));

        assertThat(description.worksWith(new AppVersion(2, 1, 0))).isTrue();
        assertThat(description.worksWith(new AppVersion(2, 2, 0))).isTrue();
        assertThat(description.worksWith(new AppVersion(2, 0, 0))).isFalse();
        assertThat(description.worksWith(new AppVersion(0, 0, 7))).isTrue();
    }
}
