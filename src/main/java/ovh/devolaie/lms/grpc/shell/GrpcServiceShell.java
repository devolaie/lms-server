package ovh.devolaie.lms.grpc.shell;

import org.springframework.shell.command.annotation.Command;
import org.springframework.shell.command.annotation.Option;
import ovh.devolaie.lms.grpc.connection.GrpcRegistry;
import ovh.devolaie.lms.util.shell.ShellConfirmations;

@Command(command = "grpc service", group = "Service")
public class GrpcServiceShell {
    private final GrpcRegistry grpcRegistry;

    public GrpcServiceShell(GrpcRegistry grpcRegistry) {
        this.grpcRegistry = grpcRegistry;
    }

    @Command(
            command = "list",
            description = "\n\t\tLists services"
    )
    public String list() {
        StringBuilder connections = new StringBuilder();
        for (String connection : this.grpcRegistry.serviceList()) {
            String toolUrl = this.grpcRegistry.getToolUrl(connection);
            connections.append(connection);
            if (toolUrl != null && !toolUrl.isEmpty()) {
                connections.append(" [tool: ").append(toolUrl).append("]");
            }
            connections.append("\n");
        }
        return connections.toString();
    }

    @Command(
            command = "add",
            description = "\n\t\tAdds service with optional tool URL" +
                    "\t\tExample: grpc service add --service cpu --tool http://localhost:5174/src/index.js"
    )
    public String add(
            @Option(longNames = "service", required = true) String service,
            @Option(longNames = "tool", required = false) String toolUrl
    ) {
        if (toolUrl != null && !toolUrl.isEmpty()) {
            this.grpcRegistry.addService(service, toolUrl);
            return "Service created with tool: " + toolUrl;
        } else {
            this.grpcRegistry.addService(service);
            return "Service created (no tool)";
        }
    }

    @Command(
            command = "remove",
            description = "\n\t\tRemoves service"
    )
    public String remove(
            @Option(longNames = "service", required = true) String service
    ) {
        String question = "Are you sure you want to remove " + service + "? (y/n): ";
        if (ShellConfirmations.yesNoConfirm(question)) {
            this.grpcRegistry.removeService(service);
            return "Complete";
        } else {
            return "Denied";
        }
    }

    @Command(
            command = "set-tool",
            description = "\n\t\tSets or updates tool URL for a service\n" +
                    "\t\tExample: grpc service set-tool --service cpu --url http://localhost:5174/src/index.js"
    )
    public String setTool(
            @Option(longNames = "service", required = true) String service,
            @Option(longNames = "url", required = true) String url
    ) {
        try {
            this.grpcRegistry.setToolUrl(service, url);
            return "Tool URL set for service: " + service;
        } catch (IllegalArgumentException e) {
            return "Error: " + e.getMessage();
        }
    }

    @Command(
            command = "get-tool",
            description = "\n\t\tGets tool URL for a service"
    )
    public String getTool(
            @Option(longNames = "service", required = true) String service
    ) {
        String url = this.grpcRegistry.getToolUrl(service);
        if (url == null || url.isEmpty()) {
            return "No tool URL set for service: " + service;
        }
        return "Tool URL: " + url;
    }
}
