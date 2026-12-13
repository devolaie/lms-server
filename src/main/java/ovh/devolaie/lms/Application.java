package ovh.devolaie.lms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.shell.command.annotation.EnableCommand;
import ovh.devolaie.lms.grpc.shell.GrpcConnectionShell;
import ovh.devolaie.lms.grpc.shell.GrpcServiceShell;

@SpringBootApplication
@EnableCommand({GrpcConnectionShell.class, GrpcServiceShell.class})
@EnableScheduling
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

}
