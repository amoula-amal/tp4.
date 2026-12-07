# TP3 REST : Microservices « Calculatrice » avec Spring Boot

**Matière :** Architecture MicroServices  
**Filière :** MPSRCC1 — Faculté des Sciences de Sfax  
**Année Universitaire :** 2026-2027  

---

## Sommaire
1. [Partie A : Questions de conception](#partie-a--questions-de-conception)
2. [Partie C : Tableaux et Questions](#partie-c--tableaux-et-questions)
3. [Partie D : Questions et Observations](#partie-d--questions-et-observations)
4. [Partie E : Échange de données en JSON](#partie-e--échange-de-données-en-json)
5. [Partie F : Tests du microservice Historique](#partie-f--tests-du-microservice-historique)
6. [Questions de synthèse](#questions-de-synthèse)
7. [Guide complet des captures d'écran à insérer](#guide-complet-des-captures-décran-à-insérer)

---

## Partie A : Questions de conception

### Question A.4.1
> **Dans le TP2, le résultat d'une opération était calculé par un simple appel de méthode. Dans ce TP, il est obtenu par une requête HTTP vers un autre microservice. Citez un avantage et un inconvénient de ce choix.**

* **Avantage :** Le découplage architectural et l'évolutivité indépendante. `calcul-service` et `historique-service` peuvent être développés, mis à l'échelle (*scalabilité*) et redéployés séparément sans impacter l'autre service.
* **Inconvénient :** La latence réseau et la complexité opérationnelle. Un appel HTTP à travers le réseau est beaucoup plus lent qu'un appel direct en mémoire Java et introduit des risques de pannes réseau nécessitant une gestion d'erreurs avancée.

---

### Question A.4.2
> **Si calcul-service est arrêté, quelles requêtes du tableau A.2 continuent de fonctionner ? Lesquelles échouent ?**

* **Requêtes qui continuent de fonctionner :**
  * `GET :8082/operations` (lecture de la liste)
  * `GET :8082/operations/{id}` (lecture d'une opération précise)
  * `DELETE :8082/operations/{id}` (suppression d'une opération)  
  *Justification :* Ces requêtes n'accèdent qu'à la mémoire locale de `historique-service`.
* **Requêtes qui échouent :**
  * `GET :8081/calcul/...` (toutes les opérations directes de calcul, car le port 8081 est éteint).
  * `POST :8082/operations` et `PUT :8082/operations/{id}` (car elles ont obligatoirement besoin de contacter `calcul-service` pour calculer le résultat avant d'enregistrer).

---

### Question A.4.3
> **Pourquoi les deux microservices ne peuvent-ils pas écouter sur le même port ?**

Au niveau de la couche réseau du système d'exploitation (pile TCP/IP), un port d'écoute (`socket`) ne peut être alloué qu'à un seul processus à la fois par adresse IP. Si deux microservices tentaient d'utiliser le même port (ex. 8080), le second refuserait de démarrer avec l'erreur `BindException: Address already in use`.

---

### Question A.4.4
> **Quel code de statut HTTP historique-service doit-il renvoyer quand il ne parvient pas à joindre calcul-service ?**

Il doit renvoyer le code **`503 Service Unavailable`** (Service indisponible), qui indique que le serveur actuel fonctionne mais qu'un service en aval indispensable à la réponse est temporairement injoignable.

---

## Partie C : Tableaux et Questions

### Tableau C.2 : Correspondance Spring / JAX-RS
| Spring (TP3) | JAX-RS (TP2) | Rôle dans cet exemple |
| :--- | :--- | :--- |
| `@RestController` | *(pas d'équivalent direct)* | Déclare la classe comme contrôleur REST dont les valeurs de retour sont directement sérialisées dans le corps HTTP. |
| `@RequestMapping("/calcul")` | `@Path("/calcul")` sur la classe | Définit le préfixe d'URL de base pour tous les points de terminaison de ce contrôleur. |
| `@GetMapping("/somme")` | `@GET` + `@Path("/somme")` | Mappe les requêtes HTTP `GET /calcul/somme` sur cette méthode. |
| `produces = MediaType.TEXT_PLAIN_VALUE` | `@Produces(MediaType.TEXT_PLAIN)` | Indique que le format de données retourné est du texte brut (`text/plain`). |
| `@RequestParam("a") int a` | `@QueryParam("a") int a` | Extrait le paramètre d'URL nommé `a` depuis la query string (`?a=...`) et le convertit en entier. |
| `ResponseEntity.ok(...)` | `Response.ok(...).build()` | Construit la réponse HTTP avec le code de statut 200 (OK) et la charge utile spécifiée. |

---

### Tableau C.6 : Origine des parties de l'URL (`http://localhost:8081/calcul/somme?a=2&b=3`)
| Partie de l'URL | Origine |
| :--- | :--- |
| `localhost:8081` | Machine locale et port fixé par `server.port=8081` dans `application.properties`. |
| `/calcul` | Annotation `@RequestMapping("/calcul")` sur la classe `CalculController`. |
| `/somme` | Propriété `value = "/somme"` de l'annotation `@GetMapping` sur la méthode `somme`. |
| `?a=2&b=3` | Paramètres de requête (*query params*) lus par les annotations `@RequestParam("a")` et `@RequestParam("b")`. |

---

### Question C.1
> **Comparez cette URL avec celle du TP2 (`http://localhost:8080/RestWebApp/api/calcul/somme?a=2&b=3`). Quelles parties ont disparu, et pourquoi ?**

* **`/RestWebApp` a disparu :** C'était le nom de l'archive `.war` déployée sur Tomcat dans le TP2. Avec Spring Boot, l'application possède son propre serveur embarqué et se déploie à la racine (`context path = /`).
* **`/api` a disparu :** Dans le TP2, la classe `RestApplication` déclarait `@ApplicationPath("/api")`. Spring Boot ne nécessite plus cette classe d'activation, les contrôleurs sont accessibles dès la racine.
* **Le port est passé de `8080` à `8081` :** Choisi délibérément dans `application.properties` pour isoler chaque microservice.

---

### Question C.2
> **Remplacez GET par POST dans Postman et renvoyez la requête. Quel code de statut obtenez-vous ? Est-ce le même qu'au TP2 ?**

* **Statut obtenu :** **`405 Method Not Allowed`**.
* **Est-ce le même qu'au TP2 ?** **Oui**, dans les deux cas, le verbe HTTP `POST` n'est pas autorisé sur cette ressource qui n'accepte que `GET`.

---

## Partie D : Questions et Observations

### Question D.1
> **Au TP2, JAX-RS donnait la valeur 0 à un paramètre entier absent et la méthode somme s'exécutait. Que fait Spring dans le même cas ? Laquelle des deux attitudes vous paraît la plus conforme à REST ?**

* **Comportement de Spring :** Spring lève une exception et renvoie un code **`400 Bad Request`** car le paramètre `@RequestParam` est obligatoire par défaut (`required = true`).
* **Conformité REST :** **L'attitude de Spring est la plus conforme.** Si un paramètre requis manque, la requête du client est incorrecte. Remplacer silencieusement un paramètre absent par 0 produit un calcul erroné à l'insu du client.

---

### Question D.2
> **Avec curl ou Postman, Spring renvoie ses messages d'erreur sous forme d'objet JSON. Quels champs contient-il ?**

Il contient 4 champs standards :
1. `timestamp` : Date et heure de l'erreur.
2. `status` : Code de statut HTTP numérique (ex: `400`).
3. `error` : Intitulé standard de l'erreur (ex: `"Bad Request"`).
4. `path` : URI demandée (ex: `"/calcul/somme"`).

---

### Question D.3
> **Complétez le tableau de correspondance : à quelles annotations JAX-RS correspondent `@RequestParam` et `@PathVariable` ? Laquelle utilisera-t-on pour lire l'identifiant dans `/operations/{id}` ?**

* `@RequestParam` correspond à **`@QueryParam`** (extrait depuis la query string `?clé=valeur`).
* `@PathVariable` correspond à **`@PathParam`** (extrait directement depuis le chemin de l'URI).
* Pour lire l'identifiant dans `/operations/{id}`, on utilise **`@PathVariable("id") int id`**.

---

## Partie E : Échanger des données en JSON

### Question E.1
> **Au TP2, JSON-B avait produit `{"a":2,"b":3,"operation":"somme","resultat":5.0}`. Les deux textes JSON sont-ils équivalents pour un client ? Qui a effectué la conversion cette fois-ci ?**

* **Équivalence :** **Oui**, selon la spécification JSON (RFC 8259), un objet est une collection non ordonnée de clés/valeurs. L'ordre des champs n'a aucune importance pour le désérialiseur du client.
* **Convertisseur :** C'est **Jackson** (fourni par Spring Boot dans `spring-boot-starter-webmvc`).

---

### Question E.2
> **Pourquoi la seconde requête (`Accept: application/xml`) est-elle refusée, alors que le code de la méthode ne mentionne aucun format ?**

Parce que Spring Boot effectue la négociation de contenu (*Content Negotiation*). Le client exige du XML (`Accept: application/xml`), or l'application n'a de convertisseur disponible que pour JSON (Jackson). Ne pouvant produire le format demandé, le serveur renvoie **`406 Not Acceptable`**.

---

## Partie F : Tests du microservice Historique

### Tableau F.6 : Série de tests sur `historique-service`
| N° | Requête | Corps envoyé | Statut | Réponse obtenue |
| :---: | :--- | :--- | :---: | :--- |
| **1** | `POST /operations` | `{"operateur":"somme","a":8,"b":2}` | **201 Created** | `{"id":1,"operateur":"somme","a":8,"b":2,"resultat":10.0}` *(Header Location: `http://localhost:8082/operations/1`)* |
| **2** | `POST /operations` | `{"operateur":"division","a":7,"b":2}` | **201 Created** | `{"id":2,"operateur":"division","a":7,"b":2,"resultat":3.5}` *(Header Location: `http://localhost:8082/operations/2`)* |
| **3** | `GET /operations` | Aucun | **200 OK** | `[{"id":1,"operateur":"somme","a":8,"b":2,"resultat":10.0},{"id":2,"operateur":"division","a":7,"b":2,"resultat":3.5}]` |
| **4** | `GET /operations/2` | Aucun | **200 OK** | `{"id":2,"operateur":"division","a":7,"b":2,"resultat":3.5}` |
| **5** | `GET /operations/99` | Aucun | **404 Not Found** | *(Corps vide)* |
| **6** | `POST /operations` | `{"operateur":"division","a":7,"b":0}` | **400 Bad Request** | `{"erreur":"Calcul impossible"}` |
| **7** | `POST /operations` | `{"operateur":"racine","a":9,"b":0}` | **400 Bad Request** | `{"erreur":"Opérateur inconnu"}` |

---

### Tableau F.7 : Expérience — Arrêt de `calcul-service`
*(Arrêter calcul-service sur le port 8081 et tester)*
| N° | Requête | Corps envoyé | Statut | Réponse obtenue |
| :---: | :--- | :--- | :---: | :--- |
| **8** | `GET /operations` | Aucun | **200 OK** | Liste des opérations déjà en mémoire (opérations 1 et 2). |
| **9** | `GET /operations/1` | Aucun | **200 OK** | Détail de l'opération 1. |
| **10** | `POST /operations` | `{"operateur":"produit","a":3,"b":4}` | **503 Service Unavailable** | `{"erreur":"Calcul-service indisponible"}` |

*Après relance de `calcul-service` et renvoi de la requête 10 :*
* **Statut :** **`201 Created`**
* **Corps :** `{"id":3,"operateur":"produit","a":3,"b":4,"resultat":12.0}`

---

### Question F.1
> **Pourquoi les lectures continuent-elles de fonctionner alors que calcul-service est arrêté ? Une telle situation était-elle possible au TP2 ?**

* Les opérations sont stockées localement dans la mémoire d'`historique-service` (`OperationService`). La consultation ne nécessite aucun calcul, donc aucune requête réseau vers `calcul-service`.
* **Au TP2, ce n'était pas possible :** Tout était empaqueté dans un seul `.war`. Si Tomcat ou le service s'arrêtait, l'intégralité de l'application était inaccessible.

---

### Question F.2
> **Pendant l'arrêt de calcul-service, le client a reçu une réponse 503 en moins d'une seconde. Que se serait-il passé sans le bloc `catch (ResourceAccessException e)` ?**

Sans ce bloc, l'exception réseau n'aurait pas été gérée par notre contrôleur. Spring Boot aurait renvoyé un statut **`500 Internal Server Error`** générique, sans message explicatif pour le client.

---

### Tableau F.8 : Modification (`PUT /operations/{id}`)
| Situation | Statut | Corps de la réponse |
| :--- | :---: | :--- |
| Aucune opération ne porte cet identifiant | **404 Not Found** | *(Corps vide)* |
| Le calcul est impossible (opérateur inconnu, division par 0) | **400 Bad Request** | `{"erreur":"Opérateur inconnu"}` ou `{"erreur":"Calcul impossible"}` |
| calcul-service est injoignable | **503 Service Unavailable** | `{"erreur":"Calcul-service indisponible"}` |
| Modification réussie | **200 OK** | L'opération modifiée : `{"id":1,"operateur":"produit","a":8,"b":2,"resultat":16.0}` |

---

### Tableau F.9 : Suppression (`DELETE /operations/{id}`)
| Situation | Statut | Corps de la réponse |
| :--- | :---: | :--- |
| Aucune opération ne porte cet identifiant | **404 Not Found** | *(Corps vide)* |
| Suppression réussie | **204 No Content** | *(Corps vide)* |

---

## Questions de synthèse

### 1. Chronologie des différences avec le TP2 (Tableau A.3)
1. **Technologie (Spring Boot vs JAX-RS) :** Observé dès l'étape **B.1** (génération du projet avec Spring Web).
2. **Découpage (Deux projets séparés) :** Observé aux étapes **B.1** et **F.1** (création de calcul-service et historique-service).
3. **Résultat de la construction (.jar vs .war) :** Observé à l'étape **C.5** (génération du jar via `mvn clean package`).
4. **Serveur (Tomcat embarqué) :** Observé à l'étape **C.5** (démarrage direct via la méthode `main`).
5. **Port (8081 et 8082) :** Observé aux étapes **C.4** et **F.1** (`application.properties`).
6. **Adresse (Disparition de /RestWebApp/api) :** Observé à l'étape **C.6**.
7. **Activation (@SpringBootApplication) :** Observé à l'étape **B.4**.
8. **Ressource REST (@RestController, @RequestMapping) :** Observé à l'étape **C.2**.
9. **Verbes HTTP (@GetMapping, @PostMapping, etc.) :** Observé aux étapes **C.2, F.5, F.8, F.9**.
10. **Paramètres (@RequestParam, @PathVariable, @RequestBody) :** Observé aux étapes **C.2, D.4, F.5**.
11. **Réponse HTTP (ResponseEntity) :** Observé à l'étape **C.2**.
12. **Conversion JSON (Jackson) :** Observé aux étapes **E.1, E.2**.
13. **Création des objets (@Service singleton) :** Observé à l'étape **C.1** et **F.4**.
14. **Communication (RestClient HTTP) :** Observé à l'étape **F.3**.

---

### 2. Tableau de correspondance complet JAX-RS vs Spring
| JAX-RS (TP2) | Spring Boot (TP3) |
| :--- | :--- |
| `@Path("/chemin")` *(classe)* | `@RestController` + `@RequestMapping("/chemin")` |
| `@Path("/chemin")` *(méthode)* | `@GetMapping("/chemin")`, `@PostMapping("/chemin")`, etc. |
| `@GET` | `@GetMapping` |
| `@POST` | `@PostMapping` |
| `@PUT` | `@PutMapping` |
| `@DELETE` | `@DeleteMapping` |
| `@QueryParam("nom")` | `@RequestParam("nom")` |
| `@PathParam("nom")` | `@PathVariable("nom")` |
| `@Consumes(MediaType.APPLICATION_JSON)` + Objet | `@RequestBody` devant le paramètre objet |
| `@Produces(MediaType.APPLICATION_JSON)` | Automatique avec `@RestController` |
| `@Produces(MediaType.TEXT_PLAIN)` | `produces = MediaType.TEXT_PLAIN_VALUE` |
| `Response.ok(...).build()` | `ResponseEntity.ok(...)` |
| `Response.status(Status.NOT_FOUND).build()` | `ResponseEntity.notFound().build()` |
| `Response.status(Status.BAD_REQUEST).entity(...).build()` | `ResponseEntity.badRequest().body(...)` |

---

### 3. Commandes sans IntelliJ (Console / Terminal)
* **Pour compiler et construire les deux microservices :**
  ```bash
  cd calcul-service && mvn clean package
  cd ../historique-service && mvn clean package
  ```
* **Pour lancer les microservices :**
  * *Console 1 :*
    ```bash
    java -jar calcul-service/target/calcul-service-0.0.1-SNAPSHOT.jar
    ```
  * *Console 2 :*
    ```bash
    java -jar historique-service/target/historique-service-0.0.1-SNAPSHOT.jar
    ```

---

### 4. Microservice vs Service Web
* **Un microservice est-il un service web ?** **Oui.** Un microservice expose ses interfaces via des protocoles du Web (comme HTTP/REST avec JSON).
* **Un service web est-il toujours un microservice ?** **Non.** Le TP2 était un service web monolithique déployé dans un Tomcat partagé contenant toute la logique métier de l'application dans un unique bloc.

---

### 5. Problème de l'adresse en dur dans `application.properties`
Si l'on lance 3 instances de `calcul-service` pour répartir la charge, l'adresse fixe `http://localhost:8081` enverra 100% des requêtes sur la première instance, rendant les deux autres inutiles. Il manque un mécanisme de **Service Discovery** (ex: Spring Cloud Netflix Eureka / Consul) et un **Load Balancer** (Spring Cloud LoadBalancer).

---

### 6. Le principe Stateless et la liste en mémoire
Le principe *stateless* interdit au serveur de mémoriser l'état de la **session du client** entre deux requêtes (chaque requête doit être autonome). Conserver la liste des opérations en mémoire constitue **l'état de la ressource métier** (l'équivalent d'une table en base de données), ce qui est parfaitement conforme à REST.

---

### 7. Répétition de POST vs PUT (Idempotence)
* `POST /operations` **n'est pas idempotent** : L'envoyer 2 fois crée deux opérations distinctes avec des identifiants différents (`id=1` puis `id=2`).
* `PUT /operations/1` **est idempotent** : L'envoyer 2 fois applique exactement la même modification à la ressource `1`. L'état final du système reste identique.
* **Différence avec le TP2 :** Aucune différence, ce comportement découle directement des spécifications HTTP/REST.

---

## Guide complet des captures d'écran à insérer

Voici la liste exacte des captures d'écran demandées par le sujet (page 22) et comment les organiser :

```
screenshots/
├── 00_consoles_8081_8082.png
├── F6_test1_POST_operations_somme.png
├── F6_test2_POST_operations_division.png
├── F6_test3_GET_operations_liste.png
├── F6_test4_GET_operations_id2.png
├── F6_test5_GET_operations_id99.png
├── F6_test6_POST_division_par_zero.png
├── F6_test7_POST_operateur_inconnu.png
├── F7_test8_GET_operations_sans_calcul.png
├── F7_test9_GET_operations_id1_sans_calcul.png
├── F7_test10_POST_produit_calcul_arrete_503.png
├── F7_test10bis_POST_produit_calcul_relance_201.png
├── F8_PUT_operations_id1_succes.png
├── F8_GET_operations_id1_apres_PUT.png
├── F9_DELETE_operations_id1_204.png
├── F9_GET_operations_id1_apres_DELETE_404.png
└── F9_DELETE_operations_id1_deja_supprime_404.png
```

1. **Capture des 2 consoles :** Montrez l'écran avec la console de `calcul-service` affichant `Tomcat started on port 8081` et la console de `historique-service` affichant `Tomcat started on port 8082`.
2. **Captures F.6 (Tests 1 à 7) :** Chaque requête Postman avec l'URL, le Body envoyé, le code de statut (201, 200, 404, 400) et la réponse reçue.
3. **Captures F.7 (Tests 8 à 10) :** Montrez le test 10 avec le statut `503 Service Unavailable`, puis avec `201 Created` après redémarrage de `calcul-service`.
4. **Captures F.8 :** La requête `PUT /operations/1` avec statut `200 OK` et le `GET /operations/1` qui confirme le résultat `16.0`.
5. **Captures F.9 :** La séquence `DELETE` (204) $\rightarrow$ `GET` (404) $\rightarrow$ `DELETE` (404).
