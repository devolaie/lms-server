package ovh.devolaie.lms.grpc.service;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ValidationResult {
    boolean success;
    String response;
    String errorMessage;

    public static ValidationResult success(String response) {
        return ValidationResult.builder()
                .success(true)
                .response(response)
                .build();
    }

    public static ValidationResult error(String errorMessage) {
        return ValidationResult.builder()
                .success(false)
                .errorMessage(errorMessage)
                .response("Validation failed: " + errorMessage)
                .build();
    }

    public static ValidationResult noValidation() {
        return ValidationResult.builder()
                .success(true)
                .response("No validation service configured")
                .build();
    }
}
