package com.appointment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AppointmentApplication {
    public static void main(String[] args) {
        usePostgresFromEnv();
        SpringApplication.run(AppointmentApplication.class, args);
    }

    /**
     * Vercel's Postgres integrations (e.g. Neon) inject PGHOST/PGUSER/PGPASSWORD/PGDATABASE.
     * If DB_URL isn't set explicitly, build the JDBC connection from those.
     */
    static void usePostgresFromEnv() {
        String host = System.getenv("PGHOST");
        if (System.getenv("DB_URL") != null || host == null) return;
        String db = System.getenv().getOrDefault("PGDATABASE", "neondb");
        System.setProperty("spring.datasource.url", "jdbc:postgresql://" + host + "/" + db + "?sslmode=require");
        System.setProperty("spring.datasource.username", System.getenv().getOrDefault("PGUSER", ""));
        System.setProperty("spring.datasource.password", System.getenv().getOrDefault("PGPASSWORD", ""));
    }
}
