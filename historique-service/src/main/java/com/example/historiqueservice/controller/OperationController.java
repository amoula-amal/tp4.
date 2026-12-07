
package com.example.historiqueservice.controller;

import com.example.historiqueservice.client.CalculClient;
import com.example.historiqueservice.config.HistoriqueParams;
import com.example.historiqueservice.model.Operation;
import com.example.historiqueservice.service.OperationService;

import feign.FeignException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/operations")
public class OperationController {

    private static final List<String> OPERATEURS =
            List.of("somme", "soustraction", "produit", "division");

    private final OperationService operationService;
    private final CalculClient calculClient;
    private final HistoriqueParams params;

    public OperationController(
            OperationService operationService,
            CalculClient calculClient,
            HistoriqueParams params) {

        this.operationService = operationService;
        this.calculClient = calculClient;
        this.params = params;
    }

    // Verifier et effectuer le calcul
    private ResponseEntity<Object> calculer(Operation op) {

        if (op == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erreur", "Operation obligatoire"));
        }

        if (op.getOperateur() == null || !OPERATEURS.contains(op.getOperateur())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erreur", "Operateur inconnu : " + op.getOperateur()));
        }

        if (op.getA() == null || op.getB() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erreur", "Les parametres a et b sont obligatoires"));
        }

        try {
            String corps = calculClient.calculer(
                    op.getOperateur(), op.getA(), op.getB());

            op.setResultat(Double.parseDouble(corps));
            return null;

        } catch (FeignException.BadRequest e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erreur", e.contentUTF8()));

        } catch (FeignException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("erreur", "calcul-service injoignable"));
        }
    }

    // POST /operations
    @PostMapping
    public ResponseEntity<Object> creer(@RequestBody Operation op) {

        if (op == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erreur", "Operation obligatoire"));
        }

        System.out.println(">>> REQUETE POST /operations: op=" +
                op.getOperateur() +
                ", a=" + op.getA() +
                ", b=" + op.getB());

        // Refuse l'operation si l'historique a atteint la taille configuree
        if (operationService.lister().size() >= params.getMaxOperations()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("erreur", "Historique plein : "
                            + params.getMaxOperations() + " operations au maximum"));
        }

        ResponseEntity<Object> erreur = calculer(op);

        if (erreur != null) {
            return erreur;
        }

        Operation nouvelle = operationService.ajouter(op);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(nouvelle.getId())
                .toUri();

        return ResponseEntity.created(location).body(nouvelle);
    }

    // GET /operations
    @GetMapping
    public List<Operation> lister() {
        return operationService.lister();
    }

    // GET /operations/{id}
    @GetMapping("/{id}")
    public ResponseEntity<Operation> lire(@PathVariable("id") int id) {

        Operation op = operationService.lire(id);

        if (op == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(op);
    }

    // PUT /operations/{id}
    @PutMapping("/{id}")
    public ResponseEntity<Object> modifier(
            @PathVariable("id") int id,
            @RequestBody Operation op) {

        if (op == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erreur", "Operation obligatoire"));
        }

        if (!operationService.existe(id)) {
            return ResponseEntity.notFound().build();
        }

        ResponseEntity<Object> erreur = calculer(op);

        if (erreur != null) {
            return erreur;
        }

        operationService.remplacer(id, op);

        return ResponseEntity.ok(op);
    }

    // DELETE /operations/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable("id") int id) {

        Operation op = operationService.supprimer(id);

        if (op == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleException(Exception e) {

        System.err.println(">>> EXCEPTION: " +
                e.getClass().getName() + " - " + e.getMessage());

        return ResponseEntity.badRequest().body(Map.of(
                "erreur", "Exception: " + e.getClass().getSimpleName(),
                "details", e.getMessage() != null ? e.getMessage() : "null"
        ));
    }
}
