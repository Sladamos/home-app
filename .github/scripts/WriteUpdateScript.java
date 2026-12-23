import com.sladamos.launcher.update.HomeAppProcess;
import com.sladamos.launcher.update.UpdateHandover;
import com.sladamos.launcher.update.UpdateInstallers;
import com.sladamos.launcher.update.UpdateScript;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Writes the update script exactly as the built HomeApp writes it, so the release check runs the real one.
 * Arguments: script, process id, wanted installer, kept installer or "-", installed HomeApp.exe.
 */
public class WriteUpdateScript {

    public static void main(String[] arguments) throws IOException {
        Path script = Path.of(arguments[0]);
        HomeAppProcess process = new HomeAppProcess(Long.parseLong(arguments[1]), "HomeApp.exe");
        Optional<Path> kept = arguments[3].equals("-") ? Optional.empty() : Optional.of(Path.of(arguments[3]));
        UpdateInstallers installers = new UpdateInstallers(Path.of(arguments[2]), kept);
        UpdateHandover handover = new UpdateHandover(process, installers, Path.of(arguments[4]));
        String text = new UpdateScript().textFor(handover);
        Files.writeString(script, text, StandardCharsets.UTF_8);
    }
}
