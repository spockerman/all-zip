package br.com.all.zip;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Sobe a API. O perfil vem de SPRING_PROFILES_ACTIVE (local, test ou production); sem perfil,
 * valem só as configurações de application.yml.
 */
@SpringBootApplication
public class Main {

    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }
}
