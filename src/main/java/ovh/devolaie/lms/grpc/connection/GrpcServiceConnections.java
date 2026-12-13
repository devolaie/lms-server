package ovh.devolaie.lms.grpc.connection;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;

@Slf4j
class GrpcServiceConnections {
    private HashMap<String, GrpcConnection> connections = new HashMap<>();
    private final ConnectionFactory factory;

    public GrpcServiceConnections() {
        this(GrpcConnection::new);
    }

    GrpcServiceConnections(ConnectionFactory factory) {
        this.factory = factory;
    }

    public ArrayList<String> connectionList() {
        return new ArrayList<String>(connections.keySet());
    }

    public void add(String address, int port, String token) {
        connections.put(address + ":" + port, factory.create(address, port, token));
        log.info("Added connection");
    }

    public void remove(String address, int port) {
        String key = address + ":" + port;
        GrpcConnection connection = connections.get(key);

        if (connection == null) {
            log.warn("Connection does not exist");
            return;
        }

        connection.shutdown();
        connections.remove(key);
    }

    public void shutdownAll() {
        for (GrpcConnection connection : connections.values()) {
            connection.shutdown();
        }
    }

    public String send(String message) {
        GrpcConnection leastLoaded = null;
        int min = Integer.MAX_VALUE;

        if (connections.isEmpty()) {
            throw new IllegalStateException("No service available");
        }

        for (GrpcConnection connection : connections.values()) {
            int count = connection.getRequestCounter();

            if (count <= min) {
                min = count;
                leastLoaded = connection;
            }
        }

        log.debug("Request stack for [{}:{}] -> {}",
                leastLoaded.getAddress(),
                leastLoaded.getPort(),
                leastLoaded.getRequestCounter()
        );

        return leastLoaded.send(message);
    }

    @FunctionalInterface
    interface ConnectionFactory {
        GrpcConnection create(String address, int port, String token);
    }
}
