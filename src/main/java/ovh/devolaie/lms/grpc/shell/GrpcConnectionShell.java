package ovh.devolaie.lms.grpc.shell;

import org.springframework.shell.command.annotation.Command;
import org.springframework.shell.command.annotation.Option;
import ovh.devolaie.lms.grpc.connection.GrpcRegistry;
import ovh.devolaie.lms.util.shell.ShellConfirmations;

@Command(
        command = "grpc connection",
        group = "Connection"
)
public class GrpcConnectionShell {
    private final GrpcRegistry grpcRegistry;

    public GrpcConnectionShell(GrpcRegistry grpcRegistry) {
        this.grpcRegistry = grpcRegistry;
    }

    @Command(
            command = "list",
            description = "\n\t\tLists connections of given service"
    )
    public String list(
            @Option(longNames = "service", shortNames = 's', required = true) String service
    ) {
        StringBuilder connections = new StringBuilder();
        for (String connection : this.grpcRegistry.connectionList(service)) {
            connections.append(connection).append("\n");
        }

        return connections.toString();
    }

    @Command(
            command = "add",
            description = "\n\t\tAdds connection to a service"
    )
    public String add(
            @Option(longNames = "address", shortNames = 'a', required = true) String address,
            @Option(longNames = "port", shortNames = 'p', required = true) int port,
            @Option(longNames = "service", shortNames = 's', required = true) String service,
            @Option(longNames = "key", shortNames = 'k', required = true) String token
    ) {
        this.grpcRegistry.addConnection(service, address, port, token);
        return "Complete";
    }

    @Command(
            command = "remove",
            description = "\n\t\tRemoves connection from service"
    )
    public String remove(
            @Option(longNames = "address", shortNames = 'a', required = true) String address,
            @Option(longNames = "port", shortNames = 'p', required = true) int port,
            @Option(longNames = "service", shortNames = 's', required = true) String service
    ) {
        String question = "Are you sure you want to remove " + service + ":" + address + ":" + port + "? (y/n): ";
        if (ShellConfirmations.yesNoConfirm(question)) {
            this.grpcRegistry.removeConnection(service, address, port);
            return "Complete";
        } else {
            return "Denied";
        }
    }
}
