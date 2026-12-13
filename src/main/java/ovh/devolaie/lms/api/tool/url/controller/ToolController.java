package ovh.devolaie.lms.api.tool.url.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ovh.devolaie.lms.api.tool.url.data.ToolDescriptor;
import ovh.devolaie.lms.grpc.connection.GrpcRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tools")
@RequiredArgsConstructor
@Slf4j
public class ToolController {
    private final GrpcRegistry grpcRegistry;

    @GetMapping
    public ResponseEntity<List<ToolDescriptor>> getEmulators() {
        log.debug("Fetching all emulators");

        Map<String, String> emulatorUrls = grpcRegistry.getAllToolUrls();
        List<ToolDescriptor> descriptors = new ArrayList<>();

        for (Map.Entry<String, String> entry : emulatorUrls.entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                descriptors.add(new ToolDescriptor(entry.getKey(), entry.getValue()));
            }
        }

        log.debug("Found {} emulator(s)", descriptors.size());
        return ResponseEntity.ok(descriptors);
    }

    @GetMapping("/{name}")
    public ResponseEntity<ToolDescriptor> getEmulator(@PathVariable String name) {
        log.debug("Fetching emulator: {}", name);

        String url = grpcRegistry.getToolUrl(name);

        if (url == null || url.isEmpty()) {
            log.warn("Emulator '{}' not found", name);
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(new ToolDescriptor(name, url));
    }
}
