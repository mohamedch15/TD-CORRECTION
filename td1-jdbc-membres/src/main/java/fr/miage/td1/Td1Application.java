package fr.miage.td1;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/*
 * Point d'entrée. @SpringBootApplication = 3 choses :
 *  - @Configuration          : cette classe peut déclarer des beans
 *  - @EnableAutoConfiguration: Spring configure tout seul ce qu'il trouve dans le pom (H2, JdbcTemplate, web...)
 *  - @ComponentScan          : Spring cherche les @Repository/@Service/@Controller
 *                              DANS CE PACKAGE ET SES SOUS-PACKAGES (fr.miage.td1.*)
 *  ⚠️ Une classe rangée hors de fr.miage.td1 n'est PAS trouvée -> "bean introuvable" / 404.
 */
@SpringBootApplication
public class Td1Application {
    public static void main(String[] args) {
        SpringApplication.run(Td1Application.class, args);
    }
}
