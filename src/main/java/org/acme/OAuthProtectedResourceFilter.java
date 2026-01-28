package org.acme;

import java.util.Arrays;

import io.quarkus.oidc.common.runtime.OidcConstants;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import io.quarkus.vertx.web.RouteFilter;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Filtre Vert.x qui intercepte les requêtes vers l'endpoint .well-known/oauth-protected-resource
 * AVANT le handler OIDC par défaut, et génère une réponse enrichie avec scopes_supported.
 *
 * Le RouteFilter avec une valeur négative s'exécute AVANT les handlers normaux.
 * En appelant response.end() sans context.next(), on empêche le handler OIDC de s'exécuter.
 */
@ApplicationScoped
public class OAuthProtectedResourceFilter {

    private static final Logger LOG = Logger.getLogger(OAuthProtectedResourceFilter.class);
    private static final String OAUTH_PROTECTED_RESOURCE_PATH = "/.well-known/oauth-protected-resource";

    @ConfigProperty(name = "quarkus.oidc.resource-metadata.scopes_supported", defaultValue = "")
    String scopesSupported;

    @ConfigProperty(name = "quarkus.oidc.auth-server-url", defaultValue = "")
    String authServerUrl;

    @ConfigProperty(name = "quarkus.oidc.resource-metadata.resource", defaultValue = "")
    String resource;

    /**
     * Filtre qui intercepte la requête oauth-protected-resource.
     * La priorité Integer.MIN_VALUE assure que ce filtre s'exécute EN PREMIER.
     */
    @RouteFilter(100)
    void interceptOAuthProtectedResource(RoutingContext context) {
        String path = context.request().path();

        if (path != null && path.endsWith(OAUTH_PROTECTED_RESOURCE_PATH)) {
            LOG.info("Intercepting oauth-protected-resource request");

            try {
                JsonObject response = new JsonObject();

                //Ajouter la resource si configurée
                if (resource != null && !resource.isBlank()) {
                    response.put(OidcConstants.RESOURCE_METADATA_RESOURCE, resource);
                }
                // Ajouter l'authorization_server
                if (authServerUrl != null && !authServerUrl.isBlank()) {
                    JsonArray authorizationServers = new JsonArray();
                    authorizationServers.add(0, authServerUrl);
                    response.put(OidcConstants.RESOURCE_METADATA_AUTHORIZATION_SERVERS, authorizationServers);
                }

                // Ajouter scopes_supported si configuré
                if (scopesSupported != null && !scopesSupported.isBlank()) {
                    JsonArray scopesArray = new JsonArray();
                    Arrays.stream(scopesSupported.split("[,\\s]+"))
                            .map(String::trim)
                            .filter(s -> !s.isEmpty())
                            .forEach(scopesArray::add);

                    response.put("scopes_supported", scopesArray);
                }

                LOG.debugf("OAuth Protected Resource response: %s", response.encode());

                // Terminer la réponse SANS appeler context.next()
                // Cela empêche le handler OIDC par défaut de s'exécuter
                context.response()
                        .putHeader("Content-Type", "application/json")
                        .end(response.encode());

                // NE PAS appeler context.next() pour empêcher le handler OIDC de s'exécuter
                return;

            } catch (Exception e) {
                LOG.error("Error generating OAuth Protected Resource response", e);
                context.response().setStatusCode(500).end();
                return;
            }
        }

        // Pour toutes les autres requêtes, continuer normalement
        context.next();
    }
}

