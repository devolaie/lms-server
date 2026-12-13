package ovh.devolaie.lms.grpc.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ovh.devolaie.lms.grpc.connection.GrpcRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class GrpcServiceTest {
    @Mock
    private GrpcRegistry grpcRegistry;

    @InjectMocks
    private GrpcService grpcValidationService;

    private String serviceName;
    private String submittedData;
    private String inputData;
    private String outputData;

    @BeforeEach
    void setup() {
        serviceName = "test-service";
        submittedData = "student solution";
        inputData = "test input";
        outputData = "expected output";
    }

    @Test
    void validate_WithValidService_ReturnsSuccessResult() {
        String expectedResponse = "All tests passed";
        when(grpcRegistry.send(eq(serviceName), any(String.class)))
                .thenReturn(expectedResponse);

        ValidationResult result = grpcValidationService.validate(
                serviceName, submittedData, inputData, outputData);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getResponse()).isEqualTo(expectedResponse);
        assertThat(result.getErrorMessage()).isNull();

        verify(grpcRegistry).send(eq(serviceName), any(String.class));
    }

    @Test
    void validate_BuildsCorrectMessage() {
        when(grpcRegistry.send(eq(serviceName), any(String.class)))
                .thenReturn("OK");

        grpcValidationService.validate(serviceName, submittedData, inputData, outputData);

        verify(grpcRegistry).send(eq(serviceName),
                eq("student solution|test input|expected output"));
    }

    @Test
    void validate_WithNullServiceName_ReturnsNoValidation() {
        ValidationResult result = grpcValidationService.validate(
                null, submittedData, inputData, outputData);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getResponse()).isEqualTo("No validation service configured");

        verify(grpcRegistry, never()).send(any(), any());
    }

    @Test
    void validate_WithBlankServiceName_ReturnsNoValidation() {
        ValidationResult result = grpcValidationService.validate(
                "  ", submittedData, inputData, outputData);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getResponse()).isEqualTo("No validation service configured");

        verify(grpcRegistry, never()).send(any(), any());
    }

    @Test
    void validate_WhenGrpcThrowsException_ReturnsErrorResult() {
        when(grpcRegistry.send(eq(serviceName), any(String.class)))
                .thenThrow(new RuntimeException("Service unavailable"));

        ValidationResult result = grpcValidationService.validate(
                serviceName, submittedData, inputData, outputData);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Validation service error");
        assertThat(result.getResponse()).contains("Validation failed");
    }

    @Test
    void validate_WithNullData_HandlesGracefully() {
        when(grpcRegistry.send(eq(serviceName), any(String.class)))
                .thenReturn("OK");

        ValidationResult result = grpcValidationService.validate(
                serviceName, null, null, null);

        assertThat(result.isSuccess()).isTrue();

        verify(grpcRegistry).send(eq(serviceName), eq("||"));
    }

    @Test
    void validate_WithComplexData_PreservesData() {
        String complexSubmitted = "function test() { return 'hello|world'; }";
        String complexInput = "input with | pipes";
        String complexOutput = "output|data|here";

        when(grpcRegistry.send(eq(serviceName), any(String.class)))
                .thenReturn("Validation complete");

        ValidationResult result = grpcValidationService.validate(
                serviceName, complexSubmitted, complexInput, complexOutput);

        assertThat(result.isSuccess()).isTrue();

        verify(grpcRegistry).send(eq(serviceName), contains(complexSubmitted));
    }

    @Test
    void validationResult_Success_CreatesCorrectObject() {
        ValidationResult result = ValidationResult.success("Test response");

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getResponse()).isEqualTo("Test response");
        assertThat(result.getErrorMessage()).isNull();
    }

    @Test
    void validationResult_Error_CreatesCorrectObject() {
        ValidationResult result = ValidationResult.error("Test error");

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).isEqualTo("Test error");
        assertThat(result.getResponse()).contains("Validation failed");
        assertThat(result.getResponse()).contains("Test error");
    }

    @Test
    void validationResult_NoValidation_CreatesCorrectObject() {
        ValidationResult result = ValidationResult.noValidation();

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getResponse()).isEqualTo("No validation service configured");
        assertThat(result.getErrorMessage()).isNull();
    }
}
