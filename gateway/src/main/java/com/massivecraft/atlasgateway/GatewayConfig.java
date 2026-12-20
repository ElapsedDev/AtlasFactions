package com.massivecraft.atlasgateway;

import com.massivecraft.factions.gateway.GatewayAuth;
import com.massivecraft.factions.gateway.GatewayEvent;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

final class GatewayConfig {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String DEFAULTS = """
            # For direct HTTPS supply a PKCS12 file and tls-password.txt in the gateway directory.
            bind=127.0.0.1
            port=8787
            tls-store=
            private-proxy=false
            workers=8
            requests-per-minute=120
            peer-requests-per-minute=1200
            sync-requests-per-minute=1200
            stale-seconds=30
            key-days=90
            keys-per-faction=10
            public-top=false
            discord=true
            hooks-per-faction=5
            hook-attempts=6
            hook-timeout-ms=5000
            hook-queue=10000
            allow-role-mentions=false
            events=*
            # Optional developer webhook destinations. Use an HTTPS URL controlled by the server owner.
            # target.audit=https://example.org/atlas
            """;

    final String bind;
    final int port;
    final String store;
    final boolean privateProxy;
    final int workers;
    final int rate;
    final int peerRate;
    final int syncRate;
    final long staleMillis;
    final long lifetime;
    final int keyLimit;
    final boolean publicTop;
    final String staffKey;
    final String portalKey;
    final boolean discord;
    final boolean mentions;
    final int hookLimit;
    final int attempts;
    final int timeout;
    final int queue;
    final Map<String, URI> targets = new HashMap<>();
    final Map<String, String> signingKeys = new HashMap<>();
    final Set<GatewayEvent> events = EnumSet.noneOf(GatewayEvent.class);

    GatewayConfig(Properties input) {
        this(input, null);
    }

    GatewayConfig(Properties input, String staffKey) {
        this(input, staffKey, null);
    }

    GatewayConfig(Properties input, String staffKey, String portalKey) {
        this.staffKey = staffKey == null ? null : validatedKey(staffKey);
        this.portalKey = portalKey == null ? null : validatedKey(portalKey);
        if (portalKey != null && portalKey.equals(staffKey)) throw new IllegalArgumentException("Use separate service keys");
        Properties p = new Properties();
        try {
            p.load(new StringReader(DEFAULTS));
        } catch (IOException failure) {
            throw new IllegalStateException(failure);
        }
        for (String name : input.stringPropertyNames()) {
            if (name.matches("target\\.[a-z][a-z0-9_-]{0,31}")) {
                URI uri = URI.create(input.getProperty(name));
                if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                        || uri.getFragment() != null || uri.getPort() == 0 || uri.getPort() > 65535) {
                    throw new IllegalArgumentException("Invalid webhook target");
                }
                targets.put(name.substring(7), uri);
            } else if (!p.containsKey(name)) {
                throw new IllegalArgumentException("Unknown setting");
            }
        }
        p.putAll(input);
        bind = p.getProperty("bind");
        if (bind.isBlank()) throw new IllegalArgumentException("Missing bind address");
        port = number(p, "port", 1, 65535);
        store = p.getProperty("tls-store");
        privateProxy = flag(p, "private-proxy");
        workers = number(p, "workers", 2, 64);
        rate = number(p, "requests-per-minute", 1, 60000);
        peerRate = number(p, "peer-requests-per-minute", 1, 60000);
        syncRate = number(p, "sync-requests-per-minute", 1, 60000);
        staleMillis = number(p, "stale-seconds", 5, 300) * 1000L;
        lifetime = number(p, "key-days", 1, 365) * 86400000L;
        keyLimit = number(p, "keys-per-faction", 1, 50);
        publicTop = flag(p, "public-top");
        discord = flag(p, "discord");
        mentions = flag(p, "allow-role-mentions");
        hookLimit = number(p, "hooks-per-faction", 1, 20);
        attempts = number(p, "hook-attempts", 1, 10);
        timeout = number(p, "hook-timeout-ms", 500, 15000);
        queue = number(p, "hook-queue", 1, 100000);
        String selected = p.getProperty("events");
        if (selected.equals("*")) events.addAll(EnumSet.allOf(GatewayEvent.class));
        else if (!selected.isBlank()) {
            for (String name : selected.split(",")) events.add(GatewayEvent.valueOf(name.trim()));
        }
    }

    static GatewayConfig load(Path directory) throws IOException {
        Path file = directory.resolve("gateway.properties");
        if (Files.notExists(file)) Files.writeString(privateFile(file), DEFAULTS);
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            properties.load(reader);
        }
        for (String name : new String[] {"bind", "port", "private-proxy"}) {
            String value = System.getenv("ATLAS_" + name.replace('-', '_').toUpperCase(java.util.Locale.ROOT));
            if (value != null) properties.setProperty(name, value);
        }
        GatewayConfig config = new GatewayConfig(properties, System.getenv("ATLAS_STAFF_KEY"), System.getenv("ATLAS_PORTAL_KEY"));
        // Target names have already passed the restricted alias syntax in the constructor.
        for (String alias : config.targets.keySet()) {
            config.signingKeys.put(alias, keyFile(directory.resolve("webhook-" + alias + ".key")));
        }
        return config;
    }

    static String secret(Path directory) throws IOException {
        String key = System.getenv("ATLAS_GATEWAY_KEY");
        return key == null ? keyFile(directory.resolve("gateway.key")) : validatedKey(key);
    }

    private static String keyFile(Path file) throws IOException {
        if (Files.notExists(file)) Files.writeString(privateFile(file), randomKey());
        return validatedKey(Files.readString(file).trim());
    }

    private static String validatedKey(String key) {
        if (!key.matches("[a-zA-Z0-9_-]{43,128}")) throw new IllegalArgumentException("Invalid gateway key");
        return key;
    }

    static char[] tlsPassword(Path directory) throws IOException {
        String password = System.getenv("ATLAS_TLS_PASSWORD");
        if (password == null) {
            password = Files.readString(directory.resolve("tls-password.txt")).replaceFirst("\\R$", "");
        }
        if (password.isEmpty() || password.contains("\n") || password.contains("\r")) {
            throw new IllegalArgumentException("Expected a single non-empty TLS password");
        }
        return password.toCharArray();
    }

    static Path privateFile(Path file) throws IOException {
        if (file.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            return Files.createFile(file, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        }
        return Files.createFile(file);
    }

    static String randomKey() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return GatewayAuth.encode(bytes);
    }

    private static int number(Properties p, String name, int min, int max) {
        int value = Integer.parseInt(p.getProperty(name));
        if (value < min || value > max) throw new IllegalArgumentException("Invalid limit");
        return value;
    }

    private static boolean flag(Properties p, String name) {
        String value = p.getProperty(name);
        if (!value.equals("true") && !value.equals("false")) throw new IllegalArgumentException("Invalid flag");
        return Boolean.parseBoolean(value);
    }
}
