package com.manuelhg.aad.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;


//Lee la sección database del application.yml y guarda los valores en los campos
//Spring convierte "driver-class-name" en "driverClassName" autom.
//@Data de Lombok genera getters y setters
@Data
@Component
@ConfigurationProperties(prefix = "database")
public class DatabaseProperties {
    private String url;
    private String username;
    private String password;
    private String driverClassName;
}
