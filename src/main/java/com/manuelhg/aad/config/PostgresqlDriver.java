package com.manuelhg.aad.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

@Component
@RequiredArgsConstructor  //genera el construscot ruq spring usa para inyectar DatabaseProperties
public class PostgresqlDriver {

    private final DatabaseProperties props;

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(props.getUrl(), props.getUsername(), props.getPassword());
    }

    @PostConstruct //Hace que initDatabase() se ejecute una vez, justo al arrancar la app
    public void initDatabase() {
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute(readResource("sql/ddl/01_schema.sql"));
            st.execute(readResource("sql/ddl/02_procedures.sql"));
        } catch (SQLException | IOException e) {
            throw new RuntimeException("Error inicializando la base de datos", e);
        }
    }

    private String readResource(String path) throws IOException {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
