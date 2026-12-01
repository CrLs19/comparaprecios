package pe.edu.utp.ajuste;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de ajuste temporal: IPC y tipo de cambio del BCRP. Puerto 8081. */
@SpringBootApplication
public class AjusteServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AjusteServiceApplication.class, args);
    }
}
