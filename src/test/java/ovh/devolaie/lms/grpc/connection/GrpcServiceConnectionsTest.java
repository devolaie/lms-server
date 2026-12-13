package ovh.devolaie.lms.grpc.connection;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class GrpcServiceConnectionsTest {
    @Test
    void testLoadBalancer() {
        GrpcConnection conn1 = mock(GrpcConnection.class);
        GrpcConnection conn2 = mock(GrpcConnection.class);
        GrpcConnection conn3 = mock(GrpcConnection.class);

        when(conn1.getRequestCounter()).thenReturn(5);
        when(conn2.getRequestCounter()).thenReturn(1);
        when(conn3.getRequestCounter()).thenReturn(3);
        when(conn2.send("msg")).thenReturn("response");

        List<GrpcConnection> mocks = Arrays.asList(conn1, conn2, conn3);
        AtomicInteger idx = new AtomicInteger(0);
        GrpcServiceConnections.ConnectionFactory factory = (addr, port, token) -> mocks.get(idx.getAndIncrement());
        GrpcServiceConnections connections = new GrpcServiceConnections(factory);

        connections.add("localhost", 50051, "token");
        connections.add("localhost", 50052, "token");
        connections.add("localhost", 50053, "token");

        String result = connections.send("msg");

        assertEquals("response", result);
    }
}
