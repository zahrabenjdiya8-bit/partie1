# E-Bank : architecture microservices agentique

Projet Spring Boot 4.2 / Spring Cloud 2026 / Spring AI 2.0 / Angular 22. Schémas et parcours de dépôt :
[docs/architecture.md](docs/architecture.md).

| Module | Rôle | Port |
| --- | --- | --- |
| `discovery-service` | Annuaire Eureka | 8761 |
| `config-service` | Configuration centralisée (Spring Cloud Config) | 8889 |
| `gateway-service` | Point d'entrée des API | 8888 |
| `customer-service` | Clients, OpenFeign et circuit breaker | 8056 |
| `ebank-service` | Comptes, opérations, publication Kafka | 8057 |
| `credit-service` | Demandes de crédit, association Telegram, outils MCP | 8058 |
| `data-analytics-service` | Statistiques en temps réel (Kafka Streams) | 8059 |
| `statement-service` | Relevés mensuels (Spring Batch) | 8060 |
| `ai-agent` | Chatbot Telegram, agent IA et client MCP | 8070 |
| `frontend` | Application Angular | 4200 |
| Docker Compose | Keycloak (8180) et Kafka (9092) | |

## Lancement

Prérequis : Docker Desktop démarré et un JDK 21 ou supérieur (à défaut, le script utilise celui d'IntelliJ).
Node.js n'est pas nécessaire : Maven en place une copie dans `frontend/node`.

```powershell
.\scripts\start-all.ps1 -Simulator
```

Si PowerShell bloque les scripts : `powershell -ExecutionPolicy Bypass -File .\scripts\start-all.ps1 -Simulator`.

Le premier lancement compile le projet et télécharge les dépendances et les images Docker. Ajoutez `-Build` après une
modification du code. Ouvrez ensuite <http://localhost:4200>. Pour arrêter :

```powershell
.\scripts\stop-all.ps1 -Infra
```

Depuis IntelliJ : `docker compose up -d`, puis lancer `DiscoveryServiceApplication`, `ConfigServiceApplication`,
et enfin les autres applications dans n'importe quel ordre.

Les bases H2 sont conservées dans `%USERPROFILE%\.ebank-data`. Pour repartir de zéro : arrêter les services, supprimer ce
dossier, puis exécuter `docker compose down -v` afin d'effacer aussi les événements Kafka.

### Chatbot

Copiez `ai-agent/secrets.properties.example` en `ai-agent/secrets.properties` (ignoré par Git) :

- `TELEGRAM_BOT_TOKEN` : jeton donné par **@BotFather** (`/newbot`). Sans lui, utilisez le simulateur ci-dessous.
- `GROQ_API_KEY` : facultatif, pour les questions libres. `/credit`, `/demandes` et `/comptes` fonctionnent sans LLM.

Le simulateur rejoue la même conversation, y compris les appels MCP :

```powershell
.\scripts\telegram-simulator.ps1
```

Il laisse choisir l'identifiant de conversation : il est désactivé par défaut et réservé à un poste de démonstration.

## Comptes de démonstration

Comptes fictifs définis dans `infra/keycloak/ebank-realm.json`, tous avec le mot de passe `demo`.

| Utilisateur | Rôle | Client E-Bank |
| --- | --- | --- |
| `mohamed` | Client | 1 |
| `imane` | Client | 2 |
| `yassine` | Client | 3 |
| `conseiller` | Conseiller | |

Console Keycloak : <http://localhost:8180> (`admin` / `admin`). Ces secrets ne conviennent qu'à un poste local.

## Scénarios à tester

1. **Dépôt Angular** : connecté en `mohamed`, *Mes crédits*, saisir montant et durée, vérifier puis confirmer. La référence s'affiche.
2. **Association Telegram** : *Telegram*, générer un code, puis envoyer `/lier CODE` au chatbot.
3. **Dépôt interrompu** : `/credit`, montant, durée, puis `/annuler`. Aucune demande n'apparaît dans *Mes crédits*.
4. **Dépôt Telegram** : `/credit`, montant, durée, `Confirmer`. La demande apparaît dans *Mes crédits*, canal Telegram.
5. **Conseiller** : dans une fenêtre privée, connecté en `conseiller`, les deux demandes sont visibles. Traiter celle de
   Telegram avec un motif : les compteurs et le délai moyen changent. Le filtre porte sur la date de dépôt.
6. **Statut client** : actualiser *Mes crédits* ; la décision et son motif sont visibles.
7. **Extension, suivi via Telegram** : envoyer `/demandes` au chatbot ; il renvoie les statuts par l'outil MCP `consulterDemandesCredit`.
8. **Droits** (Postman, dossier *Connexion* puis requêtes) : `imane` reçoit 403 sur la demande de `mohamed` ; un client reçoit
   403 sur `/api/credits/dashboard` et sur `/decision`.
9. **Temps réel** : ouvrir *Opérations en direct*, puis saisir une opération dans un autre onglet. Les cumuls changent en quelques secondes.
10. **Relevés** : en conseiller, *Relevés mensuels*, générer le mois précédent. Relancer : 0 relevé créé. En `mohamed`, *Mes
    relevés* permet de vérifier les montants et de télécharger le PDF.
11. **Panne** : arrêter `credit-service` avant `Confirmer`. Le chatbot signale l'indisponibilité ; après redémarrage, confirmer
    de nouveau n'enregistre qu'une demande.

La collection Postman est dans `postman/`. Swagger agrégé : <http://localhost:8888/swagger-ui.html>.

## Tests automatisés

```powershell
.\mvnw.cmd test
```

Ils couvrent les droits, la validation des deux canaux, le caractère définitif des décisions, l'absence de doublons, la
confirmation Telegram, les cumuls Kafka Streams et le job Spring Batch.

## Vérifier le circuit breaker

Arrêter `ebank-service`, puis appeler `GET /api/customers/1/overview` via la gateway avec le jeton de `mohamed`. La réponse
indique `bankServiceAvailable: false` et une liste de comptes vide. Le circuit `ebankService` s'ouvre après les échecs
configurés et se réessaie après 10 secondes.
