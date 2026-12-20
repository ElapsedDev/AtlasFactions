package com.massivecraft.factions.gateway;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class GatewayAuth {

    // One bridge can have at most this many unacknowledged control requests.
    public static final int MAX_PENDING_GRANTS = 64;

    private GatewayAuth() {
    }

    public static String factionIdentity(String reference) {
        int leader = reference.lastIndexOf(':');
        return leader > 0 ? reference.substring(0, leader) : reference;
    }

    public static boolean playerReference(String reference) {
        int separator = reference.lastIndexOf(':');
        return separator > 0 && reference.startsWith("player-", separator + 1);
    }

    public static String linkFingerprint(String code) {
        return fingerprint("atlas-player-link:" + code);
    }

    public static String resetFingerprint(String code) {
        return fingerprint("atlas-player-reset:" + code);
    }

    public static String fingerprint(String token) {
        try {
            return encode(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException(failure);
        }
    }

    public static String sign(String secret, String purpose, long timestamp, byte[] body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update((purpose + "\n" + timestamp + "\n").getBytes(StandardCharsets.US_ASCII));
            return encode(mac.doFinal(body));
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException(failure);
        }
    }

    public static boolean matches(String expected, String received) {
        return received != null && MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                received.getBytes(StandardCharsets.US_ASCII));
    }

    public static String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
