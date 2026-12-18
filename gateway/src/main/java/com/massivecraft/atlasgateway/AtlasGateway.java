package com.massivecraft.atlasgateway;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

public final class AtlasGateway implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(AtlasGateway.class.getName());

    private final HttpServer server;
    private final GatewayStore store;
    private final ThreadPoolExecutor pool;
    private final ScheduledExecutorService deliveries = Executors.newSingleThreadScheduledExecutor();

    public static void main(String[] args) {
        System.setProperty("sun.net.httpserver.maxReqTime", "10");
        System.setProperty("sun.net.httpserver.maxRspTime", "10");
        System.setProperty("jdk.httpserver.maxConnections", "256");
        try {
            Path directory = Path.of(".");
            GatewayConfig config = GatewayConfig.load(directory);
            String key = GatewayConfig.secret(directory);
            if (args.length == 1 && args[0].equals("--init")) {
                LOG.info("Gateway settings initialized. Keep gateway.key private.");
                return;
            }
            AtlasGateway gateway = new AtlasGateway(directory, config, key);
            Runtime.getRuntime().addShutdownHook(new Thread(gateway::close, "gateway-shutdown"));
            LOG.info("AtlasGateway listening on port " + config.port);
        } catch (Exception failure) {
            LOG.severe("Startup failed (" + failure.getClass().getSimpleName()
                    + "). Check gateway.properties, key files, TLS settings, database and port.");
            System.exit(1);
        }
    }

    AtlasGateway(Path directory, GatewayConfig config, String key)
            throws IOException, GeneralSecurityException, SQLException {
        InetSocketAddress address = new InetSocketAddress(config.bind, config.port);
        if (address.isUnresolved()) throw new IllegalArgumentException("Invalid bind address");
        if (!config.store.isEmpty()) {
            SSLContext context = tls(directory.resolve(config.store), GatewayConfig.tlsPassword(directory));
            HttpsServer https = HttpsServer.create(address, 64);
            https.setHttpsConfigurator(new HttpsConfigurator(context));
            server = https;
        } else {
            if (!address.getAddress().isLoopbackAddress() && !config.privateProxy) {
                throw new IllegalArgumentException("Require TLS outside loopback");
            }
            server = HttpServer.create(address, 64);
        }
        store = new GatewayStore(directory.resolve("gateway.db"), config);
        pool = new ThreadPoolExecutor(config.workers, config.workers, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(64));
        server.setExecutor(pool);
        server.createContext("/", new GatewayApi(config, store, key));
        deliveries.scheduleWithFixedDelay(new DeliveryWorker(config, store), 0, 100, TimeUnit.MILLISECONDS);
        server.start();
    }

    private static SSLContext tls(Path file, char[] password) throws GeneralSecurityException, IOException {
        KeyStore keys = KeyStore.getInstance("PKCS12");
        KeyManagerFactory factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        try (var stream = Files.newInputStream(file)) {
            keys.load(stream, password);
            factory.init(keys, password);
        } finally {
            java.util.Arrays.fill(password, (char) 0);
        }
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(factory.getKeyManagers(), null, null);
        return context;
    }

    @Override
    public void close() {
        server.stop(1);
        pool.shutdownNow();
        deliveries.shutdownNow();
        try {
            store.close();
        } catch (SQLException failure) {
            LOG.warning("Could not close the gateway database");
        }
    }
}
