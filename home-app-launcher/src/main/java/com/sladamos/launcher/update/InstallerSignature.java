package com.sladamos.launcher.update;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class InstallerSignature {

    private static final String INSTALLER_VARIABLE = "HOMEAPP_INSTALLER";
    private static final String MODULE_PATH_VARIABLE = "PSModulePath";
    private static final String SIGNATURE_SCRIPT = "$signature = Get-AuthenticodeSignature -LiteralPath $env:"
            + INSTALLER_VARIABLE
            + "; Write-Output $signature.Status.ToString(); Write-Output $signature.SignerCertificate.Thumbprint";
    private static final long CHECK_SECONDS = 60;

    private final Path powerShell;
    private final String expectedThumbprint;
    private final SignatureReportReader signatureReportReader = new SignatureReportReader();

    public InstallerSignature(Path powerShell, String expectedThumbprint) {
        this.powerShell = powerShell;
        this.expectedThumbprint = expectedThumbprint;
    }

    public void verify(Path installer) {
        SignatureReport signatureReport = reportOf(installer);
        if (!signatureReport.isSignedBy(expectedThumbprint)) {
            throw new UpdateFailedException("The installer " + installer.getFileName() + " is not signed by HomeApp: "
                    + signatureReport.status() + " " + signatureReport.signerThumbprint());
        }
    }

    private SignatureReport reportOf(Path installer) {
        ProcessBuilder processBuilder = new ProcessBuilder(
                        powerShell.toString(), "-NoProfile", "-NonInteractive", "-Command", SIGNATURE_SCRIPT)
                .redirectErrorStream(true);
        Map<String, String> environment = processBuilder.environment();
        environment.keySet().removeIf(variable -> variable.equalsIgnoreCase(MODULE_PATH_VARIABLE));
        environment.put(INSTALLER_VARIABLE, installer.toAbsolutePath().toString());
        try {
            Process process = processBuilder.start();
            String output = outputOf(process);
            boolean finished = process.waitFor(CHECK_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new UpdateFailedException("Checking the signature of " + installer + " took too long");
            }
            return signatureReportReader.read(output);
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not check the signature of " + installer, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new UpdateFailedException("Checking the signature of " + installer + " was interrupted", exception);
        }
    }

    private String outputOf(Process process) throws IOException {
        try (InputStream output = process.getInputStream()) {
            byte[] bytes = output.readAllBytes();
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }
}
