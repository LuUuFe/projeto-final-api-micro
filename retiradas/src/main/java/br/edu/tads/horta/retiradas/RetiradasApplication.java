package br.edu.tads.horta.retiradas;

import br.edu.tads.horta.mensagens.Mensageria;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(Mensageria.class)
public class RetiradasApplication {

    public static void main(String[] args) {
        SpringApplication.run(RetiradasApplication.class, args);
    }
}
