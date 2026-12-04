package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SignatureReportReaderTest {

    private static final String HOMEAPP_SIGNER = "DDCD336027AADDD43E96FB88C154B099B268ACDD";

    private final SignatureReportReader signatureReportReader = new SignatureReportReader();

    @Test
    void acceptsAValidSignatureOfTheExpectedSigner() {
        SignatureReport signatureReport = signatureReportReader.read("Valid\r\n" + HOMEAPP_SIGNER + "\r\n");

        assertThat(signatureReport.isSignedBy(HOMEAPP_SIGNER.toLowerCase())).isTrue();
    }

    @Test
    void refusesAValidSignatureOfSomebodyElse() {
        SignatureReport signatureReport =
                signatureReportReader.read("Valid\r\nAD714D3C4B2B794A95441375C954130E9109EF4C\r\n");

        assertThat(signatureReport.isSignedBy(HOMEAPP_SIGNER)).isFalse();
    }

    @Test
    void refusesAChangedFileSignedByTheExpectedSigner() {
        SignatureReport signatureReport = signatureReportReader.read("HashMismatch\r\n" + HOMEAPP_SIGNER + "\r\n");

        assertThat(signatureReport.isSignedBy(HOMEAPP_SIGNER)).isFalse();
    }

    @Test
    void refusesASignerThatThisComputerDoesNotTrust() {
        SignatureReport signatureReport = signatureReportReader.read("UnknownError\r\n" + HOMEAPP_SIGNER + "\r\n");

        assertThat(signatureReport.isSignedBy(HOMEAPP_SIGNER)).isFalse();
    }

    @Test
    void refusesAnUnsignedFileAndAnEmptyAnswer() {
        SignatureReport unsigned = signatureReportReader.read("NotSigned\r\n\r\n");
        SignatureReport empty = signatureReportReader.read("");

        assertThat(unsigned).isEqualTo(new SignatureReport("NotSigned", ""));
        assertThat(unsigned.isSignedBy(HOMEAPP_SIGNER)).isFalse();
        assertThat(empty.isSignedBy(HOMEAPP_SIGNER)).isFalse();
    }
}
