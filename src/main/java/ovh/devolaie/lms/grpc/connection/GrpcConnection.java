package ovh.devolaie.lms.grpc.connection;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import ovh.devolaie.lms.grpc.proto.ServiceGrpc;
import ovh.devolaie.lms.grpc.proto.ServiceReply;
import ovh.devolaie.lms.grpc.proto.ServiceRequest;
import ovh.devolaie.lms.grpc.security.BearerToken;

import java.util.concurrent.atomic.AtomicInteger;

class GrpcConnection {
    private final ServiceGrpc.ServiceBlockingStub blockingStubChannel;
    private final ManagedChannel channel;
    private final String token;

    private final String address;

    private final int port;
    private final AtomicInteger activeRequestCounter = new AtomicInteger(0);

    public GrpcConnection(String address, int port, String token) {
        this.address = address;
        this.port = port;
        this.token = token;
        this.channel =
                ManagedChannelBuilder
                        .forAddress(address, port)
                        .usePlaintext().build();
        this.blockingStubChannel =
                ServiceGrpc
                        .newBlockingStub(channel)
                        .withCallCredentials(new BearerToken(token));
    }

    GrpcConnection(String address, int port, String token, ServiceGrpc.ServiceBlockingStub stub) {
        this.address = address;
        this.port = port;
        this.token = token;
        this.channel = null;
        this.blockingStubChannel = stub;
    }

    public String getAddress() {
        return address;
    }

    public int getPort() {
        return port;
    }

    public String send(String message) {
        activeRequestCounter.incrementAndGet();

        ServiceReply reply;

        try {
            ServiceRequest request =
                    ServiceRequest
                            .newBuilder()
                            .setMessage(message)
                            .build();

            reply = blockingStubChannel.serviceFunction(request);
        } finally {
            activeRequestCounter.decrementAndGet();
        }

        return reply.getReply();
    }

    public String info() {
        return address + ":" + port;
    }

    public int getRequestCounter() {
        return activeRequestCounter.get();
    }

    public void shutdown() {
        channel.shutdown();
    }
}
