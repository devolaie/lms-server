package ovh.devolaie.lms.grpc.util;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegistryState {
    private List<ServiceState> services = new ArrayList<>();
}
