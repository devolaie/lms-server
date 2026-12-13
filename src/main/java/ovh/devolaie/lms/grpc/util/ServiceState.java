package ovh.devolaie.lms.grpc.util;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServiceState {
    private String name;
    private List<ConnectionState> connections = new ArrayList<>();
    private String toolUrl;
}
