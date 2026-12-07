package com.sladamos.launcher.update.github;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.AppVersionReader;
import com.sladamos.launcher.update.ReleaseInstaller;
import com.sladamos.launcher.update.module.ModuleRelease;
import com.sladamos.launcher.update.module.ModuleReleaseCatalog;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import tools.jackson.databind.JsonNode;

public class GitHubModuleReleaseCatalog implements ModuleReleaseCatalog {

    private static final Pattern MODULE_TAG = Pattern.compile("^([a-z][a-z0-9-]*)-v(\\d+\\.\\d+\\.\\d+)$");
    private static final BinaryOperator<ModuleRelease> NEWER =
            BinaryOperator.maxBy(Comparator.comparing(ModuleRelease::version));

    private final GitHubReleaseList releaseList;
    private final AppVersionReader appVersionReader = new AppVersionReader();

    public GitHubModuleReleaseCatalog(HttpClient httpClient, GitHubReleaseFeed releaseFeed) {
        this.releaseList = new GitHubReleaseList(httpClient, releaseFeed);
    }

    @Override
    public List<ModuleRelease> newestReleases(List<String> moduleIds) {
        if (moduleIds.isEmpty()) {
            return List.of();
        }
        List<JsonNode> releases = releaseList.releases();
        Map<String, ModuleRelease> newestReleases = releases.stream()
                .map(this::releaseOf)
                .flatMap(Optional::stream)
                .filter(release -> moduleIds.contains(release.moduleId()))
                .collect(Collectors.toMap(ModuleRelease::moduleId, release -> release, NEWER));
        Collection<ModuleRelease> found = newestReleases.values();
        return found.stream()
                .sorted(Comparator.comparing(ModuleRelease::moduleId))
                .toList();
    }

    private Optional<ModuleRelease> releaseOf(JsonNode release) {
        GitHubAssets assets = new GitHubAssets(release);
        Matcher tag = MODULE_TAG.matcher(assets.tag());
        if (!tag.matches()) {
            return Optional.empty();
        }
        String moduleId = tag.group(1);
        Optional<AppVersion> version = appVersionReader.read(tag.group(2));
        String packageName = "HomeApp-" + moduleId + "-" + tag.group(2) + ".zip";
        Optional<ReleaseInstaller> packageFile = assets.checkedFile(packageName::equals);
        Optional<URI> signature = assets.download((packageName + ".sig")::equals);
        if (version.isEmpty() || packageFile.isEmpty() || signature.isEmpty()) {
            return Optional.empty();
        }
        String notesName = "HomeApp-" + moduleId + "-" + tag.group(2) + "-changes.json";
        Optional<URI> notes = assets.download(notesName::equals);
        return Optional.of(new ModuleRelease(moduleId, version.get(), packageFile.get(), signature.get(), notes));
    }
}
