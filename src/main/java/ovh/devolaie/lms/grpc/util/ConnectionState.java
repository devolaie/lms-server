package ovh.devolaie.lms.grpc.util;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConnectionState {
    private String address;
    private int port;
    private String token;
}
