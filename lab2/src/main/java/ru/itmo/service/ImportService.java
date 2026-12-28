package ru.itmo.service;

import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.itmo.dto.ImportBand;
import ru.itmo.entity.*;
import ru.itmo.websocket.Notifier;

@Service
public class ImportService {
    private final EntityManager em;
    private final Validator validator;
    private final NameRules rules;
    private final JdbcTemplate jdbc;
    private final Notifier notifier;

    public ImportService(EntityManager em, Validator validator, NameRules rules,
                         JdbcTemplate jdbc, Notifier notifier) {
        this.em = em;
        this.validator = validator;
        this.rules = rules;
        this.jdbc = jdbc;
        this.notifier = notifier;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void save(long operation, ImportBand[] rows) {
        if (rows == null || rows.length == 0) throw bad("нужен непустой массив групп");
        for (int i = 0; i < rows.length; i++) {
            String prefix = "запись " + (i + 1) + ". ";
            ImportBand row = rows[i];
            if (row == null) throw bad(prefix + "ожидается объект");
            for (var error : validator.validate(row)) {
                throw bad(prefix + error.getPropertyPath() + " — " + error.getMessage());
            }
            try {
                insert(row);
            } catch (ResponseStatusException e) {
                throw new ResponseStatusException(e.getStatusCode(), prefix + e.getReason());
            }
        }
        jdbc.update("update import_history set status='SUCCESS', added=? where id=?", rows.length, operation);
        notifier.changed("bands");
    }

    private void insert(ImportBand row) {
        rules.band(row.name(), null);
        var c = row.coordinates();
        Coordinates coordinates = new Coordinates(c.x(), c.y());
        em.persist(coordinates);

        Album album = null;
        var a = row.bestAlbum();
        if (a != null) {
            rules.album(a.name(), null);
            album = new Album(a.name(), a.tracks());
            em.persist(album);
        }

        var person = row.frontMan();
        var l = person.location();
        Location location = null;
        if (l != null) {
            location = new Location(l.x(), l.y(), l.z());
            em.persist(location);
        }
        Person frontMan = new Person(person.name(), person.eyeColor(), person.hairColor(),
                location, person.birthday(), person.nationality());
        em.persist(frontMan);
        em.persist(new MusicBand(row.name(), coordinates, row.genre(), row.numberOfParticipants(),
                row.singlesCount(), row.description(), album, row.albumsCount(), frontMan));
        em.flush();
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
