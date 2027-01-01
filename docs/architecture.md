# Architecture E-Bank

## Vue d'ensemble

```mermaid
flowchart LR
  subgraph Clients
    NG[Application Angular<br/>:4200]
    TG[Utilisateur Telegram]
  end
  KC[Keycloak<br/>:8180]
  GW[API Gateway<br/>:8888]
  CUS[customer-service<br/>:8056]
  EB[ebank-service<br/>:8057]
  CR[credit-service<br/>:8058]
  AN[data-analytics-service<br/>:8059 · Kafka Streams]
  ST[statement-service<br/>:8060 · Spring Batch]
  BOT[ebank-chatbot-service<br/>:8070 · agent IA]
  KF[(Kafka<br/>bank-operations)]
  LLM[LLM Groq]
  DBC[(BD crédit)]
  DBE[(BD comptes)]
  DBS[(BD relevés)]

  NG -. OpenID Connect .-> KC
  NG -- REST + JWT --> GW
  GW --> CUS & EB & CR & AN & ST & BOT
  TG <-- Telegram API --> BOT
  BOT <--> LLM
  BOT == MCP Streamable HTTP ==> CR & EB & CUS
  CUS -- OpenFeign + Resilience4j --> EB
  EB -- événements --> KF --> AN
  ST -- lecture des opérations --> EB
  CR --- DBC
  EB --- DBE
  ST --- DBS
```

Transverse : tous les services lisent leur configuration dans `config-service` (:8889) et s'enregistrent dans
`discovery-service` (:8761). Chaque API vérifie elle-même la signature du jeton Keycloak et les rôles.

## Parcours 1 : dépôt depuis Angular

```mermaid
sequenceDiagram
  actor C as Client
  participant A as Angular
  participant K as Keycloak
  participant G as Gateway
  participant S as credit-service
  C->>A: ouvre l'application
  A->>K: connexion OpenID Connect (code + PKCE)
  K-->>A: jeton (sub, customer_id, roles)
  C->>A: montant, durée, puis confirmation
  A->>G: POST /api/credits + jeton
  G->>S: requête relayée si le jeton est valide
  S->>S: vérifie rôle CLIENT, montant et durée ; identité lue dans le jeton
  S-->>A: référence, statut « En attente »
```

## Parcours 2 : dépôt depuis Telegram via MCP

```mermaid
sequenceDiagram
  actor C as Client
  participant A as Angular
  participant S as credit-service
  participant B as Chatbot Telegram
  C->>A: « Générer un code » (session authentifiée)
  A->>S: POST /api/credits/telegram/code (via la gateway)
  S-->>C: code à usage unique, valable 10 minutes
  C->>B: /lier CODE
  B->>S: MCP lierCompteTelegram(code, chatId)
  S->>S: associe la conversation à l'identité du code
  C->>B: /credit, montant, durée
  B-->>C: récapitulatif (brouillon en mémoire, rien d'enregistré)
  alt Le client confirme
    C->>B: Confirmer
    B->>S: MCP deposerDemandeCredit(chatId, montant, durée, clé)
    S->>S: retrouve le client lié, applique les mêmes règles qu'Angular
    S-->>C: référence, statut « En attente »
  else Annulation, abandon ou expiration
    B->>B: brouillon supprimé, aucun appel MCP
  end
```

## Choix de conception

- **Identité Telegram** : l'outil MCP ne reçoit que l'identifiant de conversation fourni par Telegram. Le client
  est retrouvé côté serveur ; ni le message ni le LLM ne peuvent désigner un autre client.
- **LLM** : il répond aux questions libres et peut préparer un récapitulatif. Il ne dispose d'aucun outil de dépôt :
  seule la réponse « Confirmer » du client déclenche l'enregistrement.
- **Accès MCP** : `/mcp` exige le rôle `CHATBOT`, porté par un compte technique Keycloak, et n'est pas exposé par la gateway.
- **Doublons de dépôt** : chaque récapitulatif porte une clé unique ; la renvoyer après une panne rend la même référence.
- **Kafka** : une opération est d'abord enregistrée, puis publiée. Si Kafka est arrêté, elle est publiée à son retour.
  Le service d'analyse ignore un événement reçu deux fois.
- **Relevés** : unicité (compte, mois) garantie par une contrainte en base ; le job relancé écarte les relevés existants.
