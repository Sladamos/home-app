package com.sladamos.launcher.update.module;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.launcher.update.UpdateFailedException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.Signature;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleSignatureTest {

    private static final String HOME_APP_THUMBPRINT = "DDCD336027AADDD43E96FB88C154B099B268ACDD";

    @TempDir
    private Path folder;

    private final KeyPair signer = keyPair();

    @Test
    void acceptsAPackageSignedByHomeApp() throws Exception {
        Path modulePackage = packageWith("library");
        byte[] signature = signatureOf("library");

        ModuleSignature moduleSignature = new ModuleSignature(signer.getPublic());

        assertThatCode(() -> moduleSignature.verify(modulePackage, signature)).doesNotThrowAnyException();
    }

    @Test
    void rejectsAPackageChangedAfterSigning() throws Exception {
        Path modulePackage = packageWith("library with something added");
        byte[] signature = signatureOf("library");

        ModuleSignature moduleSignature = new ModuleSignature(signer.getPublic());

        assertThatThrownBy(() -> moduleSignature.verify(modulePackage, signature))
                .isInstanceOf(UpdateFailedException.class);
    }

    @Test
    void rejectsAPackageSignedBySomeoneElse() throws Exception {
        Path modulePackage = packageWith("library");
        byte[] signature = signatureOf("library");

        ModuleSignature moduleSignature = new ModuleSignature(keyPair().getPublic());

        assertThatThrownBy(() -> moduleSignature.verify(modulePackage, signature))
                .isInstanceOf(UpdateFailedException.class);
    }

    @Test
    void readsTheHomeAppSigningKey() {
        PublicKey signerKey = new ModuleSignerKey().read(HOME_APP_THUMBPRINT);

        assertThat(signerKey.getAlgorithm()).isEqualTo("RSA");
    }

    @Test
    void refusesAKeyWithAnotherThumbprint() {
        ModuleSignerKey moduleSignerKey = new ModuleSignerKey();

        assertThatThrownBy(() -> moduleSignerKey.read("0000000000000000000000000000000000000000"))
                .isInstanceOf(IllegalStateException.class);
    }

    private Path packageWith(String content) throws IOException {
        Path modulePackage = folder.resolve("HomeApp-books-2.1.0.zip");
        Files.writeString(modulePackage, content);
        return modulePackage;
    }

    private byte[] signatureOf(String content) throws GeneralSecurityException {
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(signer.getPrivate());
        signature.update(content.getBytes());
        return signature.sign();
    }

    private KeyPair keyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
