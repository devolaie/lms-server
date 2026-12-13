package ovh.devolaie.lms.grpc.connection;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ovh.devolaie.lms.grpc.util.ConnectionState;
import ovh.devolaie.lms.grpc.util.RegistryState;
import ovh.devolaie.lms.grpc.util.ServiceState;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Component
@Slf4j
public class GrpcRegistry {
    private final HashMap<String, GrpcServiceConnections> services = new HashMap<>();
    private final ServiceConnectionsFactory factory;
    private final ObjectMapper objectMapper;
    private final String storageFilePath;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final HashMap<String, String> toolUrls = new HashMap<>();
    private final HashMap<String, HashMap<String, String>> connectionTokens = new HashMap<>();

    public GrpcRegistry() {
        this(GrpcServiceConnections::new,
                Paths.get(System.getProperty("user.dir"), "grpc-registry.json").toString());
    }

    public GrpcRegistry(String storageFilePath) {
        this(GrpcServiceConnections::new, storageFilePath);
    }

    GrpcRegistry(ServiceConnectionsFactory factory, String storageFilePath) {
        this.factory = factory;
        this.storageFilePath = storageFilePath;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    @PostConstruct
    public void loadFromFile() {
        lock.writeLock().lock();

        try {
            File file = new File(storageFilePath);

            if (!file.exists()) {
                log.info(
                        "No existing registry file found. " +
                                "Starting with empty registry."
                );
                saveToFile();
                return;
            }

            log.info("Loading gRPC registry from: {}", storageFilePath);
            RegistryState state = objectMapper.readValue(
                    file, RegistryState.class);

            for (ServiceState serviceState : state.getServices()) {
                String serviceName = serviceState.getName();
                GrpcServiceConnections connections = factory.create();

                HashMap<String, String> tokens = new HashMap<>();

                for (ConnectionState connState : serviceState.getConnections()) {
                    connections.add(
                            connState.getAddress(),
                            connState.getPort(),
                            connState.getToken()
                    );

                    String connKey = connState.getAddress() + ":" + connState.getPort();
                    if (connState.getToken() != null && !connState.getToken().isEmpty()) {
                        tokens.put(connKey, connState.getToken());
                    }
                }

                services.put(serviceName, connections);
                connectionTokens.put(serviceName, tokens);

                if (serviceState.getToolUrl() != null && !serviceState.getToolUrl().isEmpty()) {
                    toolUrls.put(serviceName, serviceState.getToolUrl());
                    log.info("Restored service '{}' with {} connection(s) and tool URL: {}",
                            serviceName, serviceState.getConnections().size(), serviceState.getToolUrl());
                } else {
                    log.info("Restored service '{}' with {} connection(s)",
                            serviceName, serviceState.getConnections().size());
                }
            }

            log.info("Successfully loaded {} service(s) from file", services.size());
        } catch (IOException e) {
            log.error("Failed to load registry from file: {}", e.getMessage(), e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @PreDestroy
    public void saveOnShutdown() {
        log.info("Saving gRPC registry on shutdown...");
        saveToFile();
    }

    private void saveToFile() {
        lock.readLock().lock();

        try {
            RegistryState state = new RegistryState();
            List<ServiceState> serviceStates = new ArrayList<>();

            for (Map.Entry<String, GrpcServiceConnections> entry : services.entrySet()) {
                String serviceName = entry.getKey();
                GrpcServiceConnections connections = entry.getValue();

                ServiceState serviceState = new ServiceState();
                serviceState.setName(serviceName);
                serviceState.setConnections(new ArrayList<>());

                serviceState.setToolUrl(toolUrls.getOrDefault(serviceName, ""));

                HashMap<String, String> tokens = connectionTokens.getOrDefault(serviceName, new HashMap<>());

                List<String> connectionList = connections.connectionList();
                for (String connInfo : connectionList) {
                    String[] parts = connInfo.split(":");
                    if (parts.length == 2) {
                        ConnectionState connState = new ConnectionState();
                        connState.setAddress(parts[0]);
                        connState.setPort(Integer.parseInt(parts[1]));

                        String token = tokens.getOrDefault(connInfo, "");
                        connState.setToken(token);

                        serviceState.getConnections().add(connState);
                    }
                }

                serviceStates.add(serviceState);
            }

            state.setServices(serviceStates);

            Path path = Paths.get(storageFilePath);
            Files.createDirectories(path.getParent());

            objectMapper.writeValue(new File(storageFilePath), state);
            log.debug("Registry saved to file: {}", storageFilePath);
        } catch (IOException e) {
            log.error("Failed to save registry to file: {}", e.getMessage(), e);
        } finally {
            lock.readLock().unlock();
        }
    }

    public ArrayList<String> serviceList() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(services.keySet());
        } finally {
            lock.readLock().unlock();
        }
    }

    public ArrayList<String> connectionList(String service) {
        lock.readLock().lock();

        try {
            GrpcServiceConnections connections = services.get(service);

            if (connections != null) {
                return connections.connectionList();
            } else {
                log.warn("Service '{}' does not exist", service);
                return new ArrayList<>();
            }
        } finally {
            lock.readLock().unlock();
        }
    }

    public void addService(String service) {
        addService(service, null);
    }

    public void addService(String service, String toolUrl) {
        lock.writeLock().lock();

        try {
            if (services.get(service) == null) {
                log.info("Creating service '{}' with tool URL: {}", service, toolUrl);
                GrpcServiceConnections newConnections = factory.create();
                services.put(service, newConnections);
                connectionTokens.put(service, new HashMap<>());

                if (toolUrl != null && !toolUrl.isEmpty()) {
                    toolUrls.put(service, toolUrl);
                }

                saveToFile();
                log.info("Service '{}' successfully created with tool", service);
            } else {
                log.warn("Service '{}' already exists", service);
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void removeService(String service) {
        lock.writeLock().lock();

        try {
            GrpcServiceConnections connections = services.get(service);

            if (connections != null) {
                log.info("Removing service '{}'", service);
                connections.shutdownAll();
                services.remove(service);
                toolUrls.remove(service);
                connectionTokens.remove(service);
                saveToFile();
                log.info("Service '{}' successfully removed", service);
            } else {
                log.warn("Service '{}' does not exist", service);
            }
        } finally {
            lock.writeLock().unlock();
        }

    }

    public void addConnection(String service, String address, int port, String token) {
        lock.writeLock().lock();

        try {
            if (services.get(service) == null) {
                log.warn("Service '{}' does not exist. Creating it automatically.", service);
                addService(service);
            }

            GrpcServiceConnections existingConnections = services.get(service);
            existingConnections.add(address, port, token);

            String connKey = address + ":" + port;
            HashMap<String, String> tokens = connectionTokens.computeIfAbsent(service, k -> new HashMap<>());
            if (token != null && !token.isEmpty()) {
                tokens.put(connKey, token);
            }

            saveToFile();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void removeConnection(String service, String address, int port) {
        lock.writeLock().lock();

        try {
            if (services.get(service) == null) {
                log.warn("Service '{}' does not exist", service);
                return;
            }

            GrpcServiceConnections conn = services.get(service);
            conn.remove(address, port);

            String connKey = address + ":" + port;
            HashMap<String, String> tokens = connectionTokens.get(service);
            if (tokens != null) {
                tokens.remove(connKey);
            }

            saveToFile();
        } finally {
            lock.writeLock().unlock();
        }

    }

    public String send(String service, String message) {
        lock.readLock().lock();

        try {
            if (services.get(service) == null) {
                String error = "Service '" + service + "' does not exist";
                log.error(error);
                throw new IllegalArgumentException(error);
            }

            GrpcServiceConnections conn = services.get(service);
            return conn.send(message);
        } finally {
            lock.readLock().unlock();
        }
    }

    public void setToolUrl(String service, String url) {
        lock.writeLock().lock();
        try {
            if (!services.containsKey(service)) {
                log.warn("Service '{}' does not exist", service);
                throw new IllegalArgumentException("Service does not exist");
            }

            toolUrls.put(service, url);
            saveToFile();
            log.info("Set tool URL for service '{}': {}", service, url);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public String getToolUrl(String service) {
        lock.readLock().lock();
        try {
            return toolUrls.get(service);
        } finally {
            lock.readLock().unlock();
        }
    }

    public Map<String, String> getAllToolUrls() {
        lock.readLock().lock();
        try {
            return new HashMap<>(toolUrls);
        } finally {
            lock.readLock().unlock();
        }
    }

    public void clear() {
        lock.writeLock().lock();
        try {
            for (GrpcServiceConnections connections : services.values()) {
                connections.shutdownAll();
            }
            services.clear();
            toolUrls.clear();
            connectionTokens.clear();
            saveToFile();
            log.info("Registry cleared");
        } finally {
            lock.writeLock().unlock();
        }
    }

    @FunctionalInterface
    interface ServiceConnectionsFactory {
        GrpcServiceConnections create();
    }
}