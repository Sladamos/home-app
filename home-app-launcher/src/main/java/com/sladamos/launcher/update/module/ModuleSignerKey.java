package com.sladamos.launcher.update.module;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.HexFormat;

public class ModuleSignerKey {

    private static final String CERTIFICATE = "/module-signer.cer";

    public PublicKey read(String expectedThumbprint) {
        try (InputStream input = ModuleSignerKey.class.getResourceAsStream(CERTIFICATE)) {
            if (input == null) {
                throw new IllegalStateException("HomeApp is missing " + CERTIFICATE);
            }
            CertificateFactory certificates = CertificateFactory.getInstance("X.509");
            Certificate certificate = certificates.generateCertificate(input);
            byte[] encoded = certificate.getEncoded();
            byte[] thumbprint = MessageDigest.getInstance("SHA-1").digest(encoded);
            String thumbprintText = HexFormat.of().formatHex(thumbprint);
            if (!thumbprintText.equalsIgnoreCase(expectedThumbprint)) {
                throw new IllegalStateException(CERTIFICATE + " is not the HomeApp signing certificate");
            }
            return certificate.getPublicKey();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not read " + CERTIFICATE, exception);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + CERTIFICATE, exception);
        }
    }
}
