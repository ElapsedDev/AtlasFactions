package com.massivecraft.atlasgateway;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GatewayConfigTest {

    @TempDir Path directory;

    @Test
    void invalidTargetPortsFailBeforeStartingTheWorker() throws Exception {
        for (int port : new int[] {0, 65536}) {
            Files.writeString(directory.resolve("gateway.properties"), "target.audit=https://example.org:" + port);
            assertThrows(IllegalArgumentException.class, () -> GatewayConfig.load(directory));
        }
    }

    @Test
    void panelCanPairAndConfigureIndependentReceiverKeysUsingOnlyFiles() throws Exception {
        Files.writeString(directory.resolve("gateway.properties"),
                "target.audit=https://example.org/audit\ntarget.alerts=https://example.org/alerts\n");
        GatewayConfig config = GatewayConfig.load(directory);
        String sync = GatewayConfig.secret(directory);
        String audit = config.signingKeys.get("audit");
        assertTrue(Files.readString(directory.resolve("gateway.key")).equals(sync));
        assertTrue(Files.readString(directory.resolve("webhook-audit.key")).equals(audit));
        assertFalse(audit.equals(sync));
        assertFalse(audit.equals(config.signingKeys.get("alerts")));
        assertTrue(GatewayConfig.load(directory).signingKeys.equals(config.signingKeys));
        Files.writeString(directory.resolve("webhook-audit.key"), "");
        assertThrows(IllegalArgumentException.class, () -> GatewayConfig.load(directory));
    }

    @Test
    void tlsPasswordFileAllowsOneLineAndPreservesSpaces() throws Exception {
        Path file = directory.resolve("tls-password.txt");
        String password = " " + GatewayConfig.randomKey() + " ";
        Files.writeString(file, password + "\r\n");
        assertTrue(Arrays.equals(password.toCharArray(), GatewayConfig.tlsPassword(directory)));
        Files.writeString(file, "\n");
        assertThrows(IllegalArgumentException.class, () -> GatewayConfig.tlsPassword(directory));
        Files.writeString(file, password + "\n" + password);
        assertThrows(IllegalArgumentException.class, () -> GatewayConfig.tlsPassword(directory));
    }
}
