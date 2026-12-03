package com.iset;

import java.util.List;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class LigneController {

    public record Resume(int id, String numero, String trajet) {}

    public record Detail(
        int id, String numero, String trajet,
        List<String> arrets, List<String> departs
    ) {}

    public record NouvelleLigne(
        @NotBlank @Size(max = 40) String numero,
        @NotBlank @Size(max = 160) String trajet,
        @NotNull @Size(min = 2, max = 50)
        List<@NotBlank @Size(max = 100) String> arrets,
        @NotNull @Size(min = 1, max = 100)
        List<@NotNull @Pattern(regexp = "([01][0-9]|2[0-3]):[0-5][0-9]") String> departs
    ) {}

    private final JdbcTemplate db;
    private final SimpleJdbcInsert insertion;

    public LigneController(JdbcTemplate db) {
        this.db = db;
        this.insertion = new SimpleJdbcInsert(db)
            .withTableName("ligne")
            .usingColumns("numero", "trajet")
            .usingGeneratedKeyColumns("id");
    }

    @GetMapping("/moi")
    public Map<String, Boolean> moi(Authentication utilisateur) {
        boolean admin = utilisateur.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_BUS_ADMIN"));
        return Map.of("admin", admin);
    }

    @GetMapping("/lignes")
    public List<Resume> liste() {
        return db.query("SELECT id, numero, trajet FROM ligne ORDER BY id",
            (rs, n) -> new Resume(rs.getInt("id"), rs.getString("numero"),
                                  rs.getString("trajet")));
    }

    @GetMapping("/lignes/{id}")
    public Detail detail(@PathVariable("id") int id) {
        Resume ligne = db.query("SELECT id, numero, trajet FROM ligne WHERE id = ?",
            (rs, n) -> new Resume(rs.getInt("id"), rs.getString("numero"),
                                  rs.getString("trajet")), id)
            .stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        List<String> arrets = db.queryForList(
            "SELECT nom FROM arret WHERE ligne_id = ? ORDER BY position",
            String.class, id);
        List<String> departs = db.queryForList(
            "SELECT heure FROM depart WHERE ligne_id = ? ORDER BY position",
            String.class, id);

        return new Detail(id, ligne.numero(), ligne.trajet(), arrets, departs);
    }

    @PostMapping("/lignes")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Resume ajouter(@Validated @RequestBody NouvelleLigne demande) {
        String numero = demande.numero().trim();
        String trajet = demande.trajet().trim();
        int id;
        try {
            id = insertion.executeAndReturnKey(
                Map.of("numero", numero, "trajet", trajet)).intValue();
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Ce numéro de ligne existe déjà.");
        }

        for (int i = 0; i < demande.arrets().size(); i++) {
            db.update("INSERT INTO arret (ligne_id, position, nom) VALUES (?, ?, ?)",
                id, i, demande.arrets().get(i).trim());
        }
        for (int i = 0; i < demande.departs().size(); i++) {
            db.update("INSERT INTO depart (ligne_id, position, heure) VALUES (?, ?, ?)",
                id, i, demande.departs().get(i));
        }
        return new Resume(id, numero, trajet);
    }

    @PutMapping("/lignes/{id}")
    @Transactional
    public Resume modifier(@PathVariable("id") int id,
                           @Validated @RequestBody NouvelleLigne demande) {
        String numero = demande.numero().trim();
        String trajet = demande.trajet().trim();

        Integer existe = db.queryForObject(
            "SELECT COUNT(*) FROM ligne WHERE id = ?", Integer.class, id);
        if (existe == null || existe == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        try {
            db.update("UPDATE ligne SET numero = ?, trajet = ? WHERE id = ?",
                numero, trajet, id);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Ce numéro de ligne existe déjà.");
        }

        db.update("DELETE FROM arret WHERE ligne_id = ?", id);
        db.update("DELETE FROM depart WHERE ligne_id = ?", id);

        for (int i = 0; i < demande.arrets().size(); i++) {
            db.update("INSERT INTO arret (ligne_id, position, nom) VALUES (?, ?, ?)",
                id, i, demande.arrets().get(i).trim());
        }
        for (int i = 0; i < demande.departs().size(); i++) {
            db.update("INSERT INTO depart (ligne_id, position, heure) VALUES (?, ?, ?)",
                id, i, demande.departs().get(i));
        }
        return new Resume(id, numero, trajet);
    }

    @DeleteMapping("/lignes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void supprimer(@PathVariable("id") int id) {
        db.update("DELETE FROM depart WHERE ligne_id = ?", id);
        db.update("DELETE FROM arret WHERE ligne_id = ?", id);
        int supprimees = db.update("DELETE FROM ligne WHERE id = ?", id);
        if (supprimees == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
