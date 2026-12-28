package ru.itmo.controller;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.core.JsonParser;
import java.io.IOException;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import ru.itmo.dto.ImportBand;
import ru.itmo.service.ImportService;

@RestController
@RequestMapping("/api/imports")
public class ImportController {
    private final ImportService service;
    private final JdbcTemplate jdbc;
    private final ObjectReader reader;

    public ImportController(ImportService service, JdbcTemplate jdbc, ObjectMapper mapper) {
        this.service = service;
        this.jdbc = jdbc;
        reader = mapper.copy().disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .readerFor(ImportBand[].class)
                .with(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
                .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
                      DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                      DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS)
                .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT);
    }

    @GetMapping
    public List<Map<String,Object>> history(@RequestAttribute String username) {
        return jdbc.queryForList("select id, username, status, added from import_history " +
                "where username=? or ?='admin' order by id desc", username, username);
    }

    @PostMapping
    public Map<String,Object> upload(@RequestAttribute String username, @RequestParam MultipartFile file) {
        long id = jdbc.queryForObject("insert into import_history(username,status) values (?, 'RUNNING') returning id",
                Long.class, username);
        try {
            ImportBand[] rows = reader.readValue(file.getInputStream());
            service.save(id, rows);
            return Map.of("id", id, "added", rows.length);
        } catch (IOException | RuntimeException e) {
            jdbc.update("update import_history set status='FAILED' where id=? and status='RUNNING'", id);
            if (e instanceof ResponseStatusException status) throw status;
            if (e instanceof IOException) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "проверь JSONчик, названия полей и типы значений");
            throw e instanceof RuntimeException runtime ? runtime : new IllegalStateException(e);
        }
    }
}
