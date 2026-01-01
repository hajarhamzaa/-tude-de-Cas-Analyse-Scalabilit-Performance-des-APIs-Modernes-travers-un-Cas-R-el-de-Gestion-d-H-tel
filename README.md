# Étude de Cas : Analyse Scalabilité/Performance des APIs Modernes

## Contexte
Plateforme de réservation d'hôtels avec comparaison des technologies REST, SOAP, GraphQL et gRPC.

## Architecture du Projet

```
api-performance-study/
├── backend/
│   ├── rest-api/          # API REST avec Spring Boot
│   ├── soap-api/          # API SOAP avec Spring Boot
│   ├── graphql-api/       # API GraphQL avec Apollo Server
│   ├── grpc-api/          # API gRPC avec Java
│   └── shared/            # Entités et services communs
├── frontend/              # Client React.js
├── database/              # Scripts et migrations SQL
├── tests/                 # Scripts de test de charge
│   ├── jmeter/
│   ├── k6/
│   ├── locust/
│   └── gatling/
├── monitoring/            # Configuration des outils de monitoring
├── docker/                # Docker et Kubernetes
├── docs/                  # Documentation
└── results/               # Résultats des tests
```

## Entités Métier

### Client
- id (Identifiant unique)
- nom (Nom du client)
- prenom (Prénom du client)
- email (Adresse e-mail)
- telephone (Numéro de téléphone)

### Chambre
- id (Identifiant unique)
- type (Type de chambre: simple, double, suite)
- prix (Prix par nuit)
- disponible (Statut de disponibilité)

### Réservation
- client (Référence au client associé)
- chambre (Référence à la chambre réservée)
- dateDebut (Date de début de séjour)
- dateFin (Date de fin de séjour)
- preferences (Préférences spécifiques pour la réservation)

## Technologies Évaluées

1. **REST** - Spring Boot
2. **SOAP** - Spring Boot Web Services
3. **GraphQL** - Apollo Server
4. **gRPC** - Java gRPC

## Outils de Test

- **Génération de charge**: JMeter, k6, Locust, Gatling
- **Monitoring**: Prometheus, Grafana, Jaeger, Elastic Stack
- **Analyse**: Apache Benchmark, wrk, Wireshark

## Scénarios de Test

### Opérations CRUD
- Créer une réservation
- Consulter une réservation
- Modifier une réservation
- Supprimer une réservation

### Variables
- **Requêtes simultanées**: 10, 100, 500, 1000
- **Taille des messages**: 1KB, 10KB, 100KB

## Métriques d'Évaluation

- **Performance**: Latence, débit
- **Ressources**: CPU, mémoire
- **Implémentation**: Complexité, temps de développement
- **Sécurité**: TLS, authentification

## Démarrage Rapide

1. Cloner le repository
2. Lancer Docker Compose pour l'infrastructure
3. Démarrer chaque API
4. Exécuter les tests de charge
5. Analyser les résultats dans Grafana

## Documentation détaillée

Voir le dossier `docs/` pour:
- Guide d'installation
- Procédures de test
- Analyse des résultats
- Recommandations
