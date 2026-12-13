package ovh.devolaie.lms.grpc.connection;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ovh.devolaie.lms.grpc.proto.ServiceGrpc;
import ovh.devolaie.lms.grpc.proto.ServiceReply;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class GrpcConnectionTest {
    private ServiceGrpc.ServiceBlockingStub stub;
    private GrpcConnection connection;

    @BeforeEach
    void setup() {
        stub = mock(ServiceGrpc.ServiceBlockingStub.class);
        connection = new GrpcConnection("localhost", 50051, "token", stub);
    }

    @Test
    void testSendIncrementsAndDecrementsCounter() {
        ServiceReply reply = ServiceReply.newBuilder().setReply("ok").build();
        when(stub.serviceFunction(any())).thenReturn(reply);

        String result = connection.send("msg");
        assertEquals("ok", result);
        assertEquals(0, connection.getRequestCounter());
    }

    @Test
    void testInfoReturnString() {
        assertEquals("localhost:50051", connection.info());
    }
}
