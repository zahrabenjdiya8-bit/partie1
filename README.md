# EBank microservices

Projet Spring Boot 4.2 / Spring Cloud 2026 organisé en quatre applications Maven :

- `discovery-service` : registre Eureka (`8761`)
- `customer-service` : clients, agrégat client + comptes et appel OpenFeign (`8056`)
- `ebank-service` : comptes bancaires (`8057`)
- `gateway-service` : routes API, découverte et Swagger agrégé (`8888`)

Chaque service métier utilise sa base H2 en mémoire. Les données d’exemple sont recréées au redémarrage.

## Lancer depuis IntelliJ

Lancer les applications dans cet ordre :

1. `DiscoveryServiceApplication`
2. `EbankServiceApplication`
3. `CustomerServiceApplication`
4. `GatewayServiceApplication`

Ou depuis PowerShell, à la racine du dépôt :

```powershell
$env:JAVA_HOME = 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.3\jbr'
.\mvnw.cmd -pl discovery-service spring-boot:run
.\mvnw.cmd -pl ebank-service spring-boot:run
.\mvnw.cmd -pl customer-service spring-boot:run
.\mvnw.cmd -pl gateway-service spring-boot:run
```

Exécuter chaque commande dans un terminal séparé. Si le wrapper Maven ne démarre pas, définir `JAVA_HOME` sur un JDK 21 ou supérieur et utiliser Maven installé.

Eureka : <http://localhost:8761>

Swagger individuel :

- Customer : <http://localhost:8056/swagger-ui.html>
- EBank : <http://localhost:8057/swagger-ui.html>

Swagger agrégé via la gateway : <http://localhost:8888/swagger-ui.html>

## Principales routes

| Méthode | URL directe | URL gateway | Usage |
| --- | --- | --- | --- |
| GET | `/api/customers` | `http://localhost:8888/api/customers` | Liste des clients |
| GET | `/api/customers/{id}` | `http://localhost:8888/api/customers/{id}` | Client par identifiant |
| GET | `/api/customers/{id}/overview` | `http://localhost:8888/api/customers/{id}/overview` | Client et comptes via Feign |
| POST | `/api/customers` | `http://localhost:8888/api/customers` | Créer un client |
| GET | `/api/accounts` | `http://localhost:8888/api/accounts` | Liste des comptes |
| GET | `/api/accounts/{id}` | `http://localhost:8888/api/accounts/{id}` | Compte par identifiant |
| GET | `/api/accounts/customer/{customerId}` | `http://localhost:8888/api/accounts/customer/{customerId}` | Comptes d’un client |
| POST | `/api/accounts` | `http://localhost:8888/api/accounts` | Créer un compte |

Pour POST un client, envoyer `Content-Type: application/json` et :

```json
{
  "name": "Salma",
  "email": "salma@example.com"
}
```

Pour POST un compte :

```json
{
  "customerId": 1,
  "type": "CURRENT",
  "balance": 12500.00
}
```

## Vérifier le circuit breaker

Arrêter temporairement `ebank-service`, puis appeler `GET /api/customers/1/overview` via la gateway. Le client reste disponible ; la réponse indique `bankServiceAvailable: false` et renvoie une liste de comptes vide. Le circuit breaker `ebankService` s’ouvre après les échecs configurés et se réessaie après 10 secondes. L’état est visible dans `/actuator/circuitbreakers` sur Customer-Service.

La collection Postman du projet se trouve dans `postman/ebank-ms-app.postman_collection.json`.
