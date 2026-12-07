
package com.example.historiqueservice.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.historiqueservice.config.HistoriqueParams;

// Expose la configuration recue. Pas de @RefreshScope : volontaire (etape E.3)
@RestController
@RequestMapping("/operations/config")
public class HistoriqueConfigController {

    private final HistoriqueParams params;

    @Value("${server.port}")
    private int port;

    @Value("${spring.profiles.active:default}")
    private String profil;

    @Value("${calculatrice.equipe:Equipe Calculatrice - FSS}")
    private String equipe;

    // Tests directs des proprietes du Config Server
    @Value("${historique.max-operations:0}")
    private int testMaxOperations;

    @Value("${historique.message:NOT_FOUND}")
    private String testMessage;

    public HistoriqueConfigController(HistoriqueParams params) {
        this.params = params;
    }

    @GetMapping
    public Map<String, Object> config() {

        Map<String, Object> reponse = new LinkedHashMap<>();

        reponse.put("service", "historique-service");
        reponse.put("port", port);
        reponse.put("profil", profil);

        // Valeurs recues par ConfigurationProperties
        reponse.put("maxOperations", params.getMaxOperations());
        reponse.put("message", params.getMessage());

        // Valeurs recues directement par @Value
        reponse.put("testMaxOperations", testMaxOperations);
        reponse.put("testMessage", testMessage);

        reponse.put("equipe", equipe);

        return reponse;
    }
}
