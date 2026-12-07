package com.sladamos.launcher.update.module;

import com.sladamos.launcher.update.UpdateFailedException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;

public class ModuleSignature {

    private static final String ALGORITHM = "SHA256withRSA";
    private static final int BUFFER_SIZE = 64 * 1024;

    private final PublicKey signerKey;

    public ModuleSignature(PublicKey signerKey) {
        this.signerKey = signerKey;
    }

    public void verify(Path modulePackage, byte[] signatureBytes) {
        try {
            Signature signature = Signature.getInstance(ALGORITHM);
            signature.initVerify(signerKey);
            byte[] buffer = new byte[BUFFER_SIZE];
            try (InputStream input = Files.newInputStream(modulePackage)) {
                int read = input.read(buffer);
                while (read >= 0) {
                    signature.update(buffer, 0, read);
                    read = input.read(buffer);
                }
            }
            if (!signature.verify(signatureBytes)) {
                throw new UpdateFailedException(modulePackage.getFileName() + " is not signed by HomeApp");
            }
        } catch (GeneralSecurityException exception) {
            throw new UpdateFailedException("Could not check the signature of " + modulePackage, exception);
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not read " + modulePackage, exception);
        }
    }
}
