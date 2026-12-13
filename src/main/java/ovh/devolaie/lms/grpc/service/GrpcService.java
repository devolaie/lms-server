package ovh.devolaie.lms.grpc.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ovh.devolaie.lms.grpc.connection.GrpcRegistry;

@Service
@RequiredArgsConstructor
@Slf4j
public class GrpcService {
    private final GrpcRegistry grpcRegistry;
    private final ObjectMapper objectMapper;

    public ValidationResult validate(
            String serviceName,
            String submittedData,
            String inputData,
            String outputData
    ) {
        if (serviceName == null || serviceName.isBlank()) {
            log.warn("No service name provided for validation");
            return ValidationResult.noValidation();
        }

        try {
            log.info(
                    "Validating submission with service: {}",
                    serviceName
            );
            String validationMessage = buildValidationMessage(
                    submittedData, inputData, outputData);

            String response = grpcRegistry.send(
                    serviceName,
                    validationMessage
            );

            log.info(
                    "Validation completed for service: {}",
                    serviceName);
            return ValidationResult.success(response);

        } catch (Exception e) {
            log.error("Validation failed for service {}: {}",
                    serviceName, e.getMessage(), e
            );
            return ValidationResult.error(
                    "Validation service error: " + e.getMessage());
        }
    }

    private String buildValidationMessage(String submittedData, String inputData, String outputData) throws Exception {
        JsonNode inputArray = objectMapper.readTree(inputData);
        JsonNode outputArray = objectMapper.readTree(outputData);

        if (!inputArray.isArray() || !outputArray.isArray()) {
            throw new IllegalArgumentException("Input and output data must be JSON arrays");
        }

        if (inputArray.size() != outputArray.size()) {
            throw new IllegalArgumentException("Input and output arrays must have same length");
        }

        ArrayNode testCases = objectMapper.createArrayNode();

        for (int i = 0; i < inputArray.size(); i++) {
            ObjectNode testCase = objectMapper.createObjectNode();
            testCase.set("input", inputArray.get(i));
            testCase.set("output", outputArray.get(i));
            testCases.add(testCase);
        }

        String grpcInput = submittedData + "|" + objectMapper.writeValueAsString(testCases);

        return grpcInput;
    }
}
