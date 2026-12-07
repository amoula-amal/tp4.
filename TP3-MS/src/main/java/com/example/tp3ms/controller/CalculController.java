package com.example.tp3ms.controller;

import com.example.tp3ms.service.Calculatrice;
import com.example.tp3ms.model.Resultat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/calcul")
@RefreshScope
public class CalculController {

    private final Calculatrice calculatrice;

    // Port de cette instance
    @Value("${server.port}")
    private int port;

    // Limite maximale des operandes depuis Config Server
    @Value("${calcul.max-operande}")
    private int maxOperande;

    public CalculController(Calculatrice calculatrice) {
        this.calculatrice = calculatrice;
    }

    // Verification de la limite des operandes
    private ResponseEntity<String> verifierLimite(int a, int b) {

        if (Math.abs((long) a) > maxOperande ||
                Math.abs((long) b) > maxOperande) {

            return ResponseEntity.badRequest()
                    .body("Erreur : operande hors limite (max "
                            + maxOperande + ")");
        }

        return null;
    }

    @GetMapping("/somme")
    public ResponseEntity<?> somme(
            @RequestParam int a,
            @RequestParam int b) {

        ResponseEntity<String> erreur = verifierLimite(a, b);
        if (erreur != null) return erreur;

        System.out.println("[calcul-service:" + port + "] somme " + a + "+" + b);

        return ResponseEntity.ok(calculatrice.somme(a, b));
    }

    @GetMapping("/soustraction")
    public ResponseEntity<?> soustraction(
            @RequestParam int a,
            @RequestParam int b) {

        ResponseEntity<String> erreur = verifierLimite(a, b);
        if (erreur != null) return erreur;

        System.out.println("[calcul-service:" + port + "] soustraction " + a + "-" + b);

        return ResponseEntity.ok(calculatrice.soustraction(a, b));
    }

    @GetMapping("/produit")
    public ResponseEntity<?> produit(
            @RequestParam int a,
            @RequestParam int b) {

        ResponseEntity<String> erreur = verifierLimite(a, b);
        if (erreur != null) return erreur;

        System.out.println("[calcul-service:" + port + "] produit " + a + "*" + b);

        return ResponseEntity.ok(calculatrice.produit(a, b));
    }

    @GetMapping(value = "/division", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> division(
            @RequestParam("a") int a,
            @RequestParam("b") int b) {

        ResponseEntity<String> erreur = verifierLimite(a, b);
        if (erreur != null) return erreur;

        System.out.println("[calcul-service:" + port + "] division " + a + "/" + b);

        if (b == 0) {
            return ResponseEntity.badRequest()
                    .body("Erreur : division par 0 impossible");
        }

        double result = calculatrice.division(a, b);

        return ResponseEntity.ok(String.valueOf(result));
    }

    @GetMapping(value = "/produit/{a}/{b}", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> produitChemin(
            @PathVariable("a") int a,
            @PathVariable("b") int b) {

        ResponseEntity<String> erreur = verifierLimite(a, b);
        if (erreur != null) return erreur;

        System.out.println("[calcul-service:" + port + "] produit " + a + "*" + b);

        int result = calculatrice.produit(a, b);

        return ResponseEntity.ok(String.valueOf(result));
    }

    @GetMapping("/somme/detail")
    public ResponseEntity<?> sommeDetail(
            @RequestParam("a") int a,
            @RequestParam("b") int b) {

        ResponseEntity<String> erreur = verifierLimite(a, b);
        if (erreur != null) return erreur;

        System.out.println("[calcul-service:" + port + "] somme " + a + "+" + b);

        Resultat resultat = new Resultat(
                "somme",
                a,
                b,
                calculatrice.somme(a, b)
        );

        return ResponseEntity.ok(resultat);
    }
}
