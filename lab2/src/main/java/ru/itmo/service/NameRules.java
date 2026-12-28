package ru.itmo.service;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class NameRules {
    private final JdbcTemplate jdbc;

    public NameRules(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void lock() {
        jdbc.execute("select pg_advisory_xact_lock(3313, 202612)");
    }

    public void band(String name, Integer id) {
        check("music_band", name, id, "Группа");
    }

    public void album(String name, Integer id) {
        check("album", name, id, "Альбом");
    }

    private void check(String table, String name, Integer id, String type) {
        lock();
        String query = "select exists(select 1 from " + table +
                " where lower(trim(name)) = lower(trim(?)) and id <> ?)";
        if (Boolean.TRUE.equals(jdbc.queryForObject(query, Boolean.class, name, id == null ? -1 : id))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, type + " с таким названием уже есть");
        }
    }
}
