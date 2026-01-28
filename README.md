# 🌤️ Weather MCP Server

[![Quarkus](https://img.shields.io/badge/Quarkus-3.30.6-blue.svg)](https://quarkus.io/)
[![MCP](https://img.shields.io/badge/MCP-1.8.1-green.svg)](https://github.com/quarkiverse/quarkus-mcp-server)
[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://openjdk.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-blue.svg)](https://docs.docker.com/compose/)

Un serveur **Model Context Protocol (MCP)** sécurisé construit avec **Quarkus** pour fournir des données météorologiques en temps réel via l'API Weather.gov.

## 🎯 Fonctionnalités

- **🔐 OAuth 2.0 / OpenID Connect** : Authentification sécurisée avec Keycloak
- **🌡️ API Météo** : Récupération des alertes et prévisions météo pour les États-Unis
- **🔌 Protocole MCP** : Compatible avec les clients MCP comme Claude Desktop
- **🐳 Docker Ready** : Stack complète containerisée (Keycloak, Nginx, Weather App)
- **🛡️ CORS Configuré** : Support des requêtes cross-origin pour les clients web

## 🏗️ Architecture

```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│   MCP Client    │────▶│     Nginx       │────▶│  Weather App    │
│ (Claude, etc.)  │     │   (Reverse      │     │   (Quarkus)     │
└─────────────────┘     │    Proxy)       │     └────────┬────────┘
                        └────────┬────────┘              │
                                 │                       │
                        ┌────────▼────────┐     ┌────────▼────────┐
                        │    Keycloak     │     │  Weather.gov    │
                        │   (OAuth/OIDC)  │     │     API         │
                        └─────────────────┘     └─────────────────┘
```

## 🛠️ Technologies

| Composant | Technologie |
|-----------|-------------|
| Backend | Quarkus 3.30.6 (Java 17+) |
| Protocole | MCP Server HTTP 1.8.1 |
| Authentification | Keycloak 26.5.1 + OIDC |
| Reverse Proxy | Nginx |
| Conteneurisation | Docker Compose |
| API Externe | Weather.gov API |

## 🚀 Démarrage Rapide

### Prérequis

- Java 17+
- Maven 3.9+
- Docker & Docker Compose

### Option 1: Lancement avec Docker Compose (Recommandé)

```bash
# Construire et lancer tous les services
cd docker
docker-compose up --build -d

# Vérifier les logs
docker-compose logs -f weather-app
```

**Services disponibles :**
- Weather MCP Server: `http://localhost:8080`
- Keycloak Admin: `http://localhost:8180/auth` (admin/admin)
- MCP Inspector: `http://localhost:6274`

### Option 2: Lancement Local

```bash
# Compiler le projet
./mvnw clean package

# Lancer l'application
java -jar target/weather-1.0.0-SNAPSHOT-runner.jar
```

## 🔧 Configuration

### Variables d'environnement principales

| Variable | Description | Défaut |
|----------|-------------|--------|
| `QUARKUS_OIDC_AUTH_SERVER_URL` | URL du serveur Keycloak | `http://localhost:8180/realms/quarkus` |
| `QUARKUS_HTTP_PORT` | Port HTTP | `8080` |
| `QUARKUS_HTTP_CORS_ORIGINS` | Origines CORS autorisées | `http://localhost:6274` |

### Fichier application.properties

```properties
# OIDC Configuration
quarkus.oidc.auth-server-url=${keycloak.url}/realms/quarkus
quarkus.oidc.token.audience=http://localhost:8080/mcp/sse
quarkus.oidc.resource-metadata.scopes_supported=mcp:resources mcp:tools mcp:prompts

# Security
quarkus.http.auth.permission.mcp-endpoints.paths=/mcp/sse
quarkus.http.auth.permission.mcp-endpoints.policy=authenticated
```

## 📡 Endpoints MCP

### Tools disponibles

| Outil | Description | Paramètres |
|-------|-------------|------------|
| `getAlerts` | Récupère les alertes météo pour un état US | `state` (ex: CA, NY) |
| `getForecast` | Récupère les prévisions météo | `latitude`, `longitude` |

### Endpoints OAuth

| Endpoint | Description |
|----------|-------------|
| `/.well-known/oauth-protected-resource` | Métadonnées de la ressource protégée |
| `/.well-known/oauth-authorization-server` | Redirection vers Keycloak |
| `/mcp/sse` | Endpoint SSE pour les clients MCP |

## 🔐 Sécurité

Le projet implémente une sécurité complète OAuth 2.0 :

1. **Authentification** : Token Bearer via Keycloak
2. **Autorisation** : Permissions basées sur les scopes (`mcp:read`, `mcp:tools`, etc.)
3. **Filtre personnalisé** : `OAuthProtectedResourceFilter` pour enrichir les métadonnées OAuth

## 🧪 Tests

```bash
# Lancer les tests unitaires
./mvnw test

# Lancer les tests d'intégration
./mvnw verify
```

## 📁 Structure du Projet

```
weather/
├── docker/
│   ├── docker-compose.yml      # Orchestration des services
│   ├── quarkus-realm.json      # Configuration Keycloak
│   └── nginx/
│       └── conf.d/             # Configuration Nginx
├── src/main/
│   ├── java/org/acme/
│   │   ├── Weather.java                      # Logique MCP Tools
│   │   └── OAuthProtectedResourceFilter.java # Filtre OAuth
│   └── resources/
│       └── application.properties
└── pom.xml
```

## 🤝 Contribution

Les contributions sont les bienvenues ! N'hésitez pas à ouvrir une issue ou une pull request.

## 📄 Licence

Ce projet est sous licence MIT - voir le fichier [LICENSE](LICENSE) pour plus de détails.

## 👤 Auteur

**Bouchouareb Bayat**
- GitHub: [@bouchouarebayat](https://github.com/bouchouarebayat)

---

⭐ Si ce projet vous a été utile, n'hésitez pas à lui donner une étoile !
