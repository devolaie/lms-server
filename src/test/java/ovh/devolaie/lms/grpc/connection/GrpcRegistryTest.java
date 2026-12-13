package ovh.devolaie.lms.grpc.connection;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.junit.jupiter.MockitoExtension;
import ovh.devolaie.lms.grpc.util.RegistryState;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class GrpcRegistryTest {
    @TempDir
    Path tempDir;

    private GrpcRegistry registry;
    private String testFilePath;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setup() {
        testFilePath = tempDir.resolve("test-grpc-registry.json").toString();
        registry = new GrpcRegistry(testFilePath);
        objectMapper = new ObjectMapper();
    }

    @AfterEach
    void teardown() {
        registry.clear();
    }

    @Test
    void addService_CreatesServiceAndSavesToFile() throws IOException {
        registry.addService("test-service");

        assertThat(registry.serviceList()).contains("test-service");

        File file = new File(testFilePath);
        assertThat(file).exists();

        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices()).hasSize(1);
        assertThat(state.getServices().get(0).getName()).isEqualTo("test-service");
        assertThat(state.getServices().get(0).getConnections()).isEmpty();
    }

    @Test
    void addService_WhenAlreadyExists_DoesNotDuplicate() {
        registry.addService("test-service");

        registry.addService("test-service");

        assertThat(registry.serviceList()).hasSize(1);
    }

    @Test
    void removeService_DeletesServiceAndUpdatesFile() throws IOException {
        registry.addService("test-service");

        registry.removeService("test-service");

        assertThat(registry.serviceList()).isEmpty();

        File file = new File(testFilePath);
        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices()).isEmpty();
    }

    @Test
    void removeService_WhenNotExists_DoesNotThrow() {
        assertThatCode(() -> registry.removeService("nonexistent"))
                .doesNotThrowAnyException();
    }

    @Test
    void addMultipleServices_AllSavedToFile() throws IOException {
        registry.addService("service1");
        registry.addService("service2");
        registry.addService("service3");

        assertThat(registry.serviceList()).containsExactlyInAnyOrder(
                "service1", "service2", "service3");

        File file = new File(testFilePath);
        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices()).hasSize(3);
    }

    @Test
    void addConnection_ToExistingService_SavesConnection() throws IOException {
        registry.addService("test-service");

        registry.addConnection("test-service", "localhost", 9090, "token123");

        List<String> connections = registry.connectionList("test-service");
        assertThat(connections).contains("localhost:9090");

        File file = new File(testFilePath);
        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices().get(0).getConnections()).hasSize(1);
        assertThat(state.getServices().get(0).getConnections().get(0).getAddress())
                .isEqualTo("localhost");
        assertThat(state.getServices().get(0).getConnections().get(0).getPort())
                .isEqualTo(9090);
    }

    @Test
    void addConnection_ToNonExistentService_CreatesServiceAndAddsConnection() {
        registry.addConnection("auto-service", "localhost", 9090, "token");

        assertThat(registry.serviceList()).contains("auto-service");
        assertThat(registry.connectionList("auto-service")).contains("localhost:9090");
    }

    @Test
    void addConnection_Multiple_AllSaved() throws IOException {
        registry.addService("test-service");

        registry.addConnection("test-service", "localhost", 9090, "token1");
        registry.addConnection("test-service", "localhost", 9091, "token2");
        registry.addConnection("test-service", "10.0.0.1", 8080, "token3");

        List<String> connections = registry.connectionList("test-service");
        assertThat(connections).hasSize(3);
        assertThat(connections).contains("localhost:9090", "localhost:9091", "10.0.0.1:8080");

        File file = new File(testFilePath);
        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices().get(0).getConnections()).hasSize(3);
    }

    @Test
    void removeConnection_RemovesAndUpdatesFile() throws IOException {
        registry.addService("test-service");
        registry.addConnection("test-service", "localhost", 9090, "token");
        registry.addConnection("test-service", "localhost", 9091, "token");

        registry.removeConnection("test-service", "localhost", 9090);

        List<String> connections = registry.connectionList("test-service");
        assertThat(connections).hasSize(1);
        assertThat(connections).contains("localhost:9091");

        File file = new File(testFilePath);
        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices().get(0).getConnections()).hasSize(1);
    }

    @Test
    void loadFromFile_RestoresServices() {
        registry.addService("service1");
        registry.addService("service2");
        registry.addConnection("service1", "localhost", 9090, "token1");
        registry.addConnection("service1", "localhost", 9091, "token2");
        registry.addConnection("service2", "10.0.0.1", 8080, "token3");

        GrpcRegistry newRegistry = new GrpcRegistry(testFilePath);
        newRegistry.loadFromFile();

        assertThat(newRegistry.serviceList()).containsExactlyInAnyOrder("service1", "service2");
        assertThat(newRegistry.connectionList("service1")).hasSize(2);
        assertThat(newRegistry.connectionList("service2")).hasSize(1);
    }

    @Test
    void loadFromFile_WhenFileDoesNotExist_CreatesEmptyFile() {
        String newPath = tempDir.resolve("new-file.json").toString();
        GrpcRegistry newRegistry = new GrpcRegistry(newPath);

        newRegistry.loadFromFile();

        assertThat(newRegistry.serviceList()).isEmpty();
        assertThat(new File(newPath)).exists();
    }

    @Test
    void clear_RemovesAllServicesAndUpdatesFile() throws IOException {
        registry.addService("service1");
        registry.addService("service2");
        registry.addConnection("service1", "localhost", 9090, "token");

        registry.clear();

        assertThat(registry.serviceList()).isEmpty();

        File file = new File(testFilePath);
        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices()).isEmpty();
    }

    @Test
    void persistEmptyService_SavesServiceWithNoConnections() throws IOException {
        registry.addService("empty-service");

        assertThat(registry.connectionList("empty-service")).isEmpty();

        File file = new File(testFilePath);
        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices()).hasSize(1);
        assertThat(state.getServices().get(0).getName()).isEqualTo("empty-service");
        assertThat(state.getServices().get(0).getConnections()).isEmpty();
    }

    @Test
    void send_WhenServiceNotExists_ThrowsException() {
        assertThatThrownBy(() -> registry.send("nonexistent", "message"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("does not exist");
    }

    @Test
    void concurrentModifications_MaintainConsistency() throws InterruptedException {
        int threadCount = 10;
        Thread[] threads = new Thread[threadCount];

        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            threads[i] = new Thread(() -> {
                registry.addService("service-" + index);
                registry.addConnection("service-" + index, "localhost", 9090 + index, "token");
            });
            threads[i].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        assertThat(registry.serviceList()).hasSize(threadCount);
        for (int i = 0; i < threadCount; i++) {
            assertThat(registry.connectionList("service-" + i)).hasSize(1);
        }
    }

    @Test
    void completeLifecycle_CreateModifyDeleteAndRestore() throws IOException {
        registry.addService("service-a");
        registry.addService("service-b");
        registry.addConnection("service-a", "localhost", 9090, "token1");
        registry.addConnection("service-a", "localhost", 9091, "token2");
        registry.addConnection("service-b", "10.0.0.1", 8080, "token3");

        registry.removeConnection("service-a", "localhost", 9091);
        registry.addConnection("service-b", "10.0.0.2", 8080, "token4");

        assertThat(registry.connectionList("service-a")).hasSize(1);
        assertThat(registry.connectionList("service-b")).hasSize(2);

        GrpcRegistry restored = new GrpcRegistry(testFilePath);
        restored.loadFromFile();

        assertThat(restored.serviceList()).containsExactlyInAnyOrder("service-a", "service-b");
        assertThat(restored.connectionList("service-a")).hasSize(1);
        assertThat(restored.connectionList("service-b")).hasSize(2);

        restored.removeService("service-a");

        File file = new File(testFilePath);
        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices()).hasSize(1);
        assertThat(state.getServices().get(0).getName()).isEqualTo("service-b");
    }

    @Test
    void jsonFormat_isReadableAndValid() throws IOException {
        registry.addService("cpu-validator");
        registry.addConnection("cpu-validator", "localhost", 9090, "secret1");
        registry.addConnection("cpu-validator", "localhost", 9091, "secret2");
        registry.addService("java-validator");
        registry.addConnection("java-validator", "10.0.0.1", 8080, "secret3");
        registry.addService("empty-service");

        File file = new File(testFilePath);
        String json = new String(java.nio.file.Files.readAllBytes(file.toPath()));

        assertThat(json).contains("cpu-validator");
        assertThat(json).contains("java-validator");
        assertThat(json).contains("empty-service");
        assertThat(json).contains("localhost");
        assertThat(json).contains("9090");
        assertThat(json).contains("10.0.0.1");

        RegistryState state = objectMapper.readValue(
                file, RegistryState.class);
        assertThat(state.getServices()).hasSize(3);
    }
}
