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
 * Vert.x filter that intercepts requests to the .well-known/oauth-protected-resource endpoint
 * BEFORE the default OIDC handler, and generates an enriched response with scopes_supported.
 *
 * A RouteFilter with a negative value runs BEFORE normal handlers.
 * By calling response.end() without context.next(), we prevent the OIDC handler from executing.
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
     * Filter that intercepts the oauth-protected-resource request.
     * The priority Integer.MIN_VALUE ensures this filter runs FIRST.
     */
    @RouteFilter(100)
    void interceptOAuthProtectedResource(RoutingContext context) {
        String path = context.request().path();

        if (path != null && path.endsWith(OAUTH_PROTECTED_RESOURCE_PATH)) {
            LOG.info("Intercepting oauth-protected-resource request");

            try {
                JsonObject response = new JsonObject();

                //add the resource
                if (resource != null && !resource.isBlank()) {
                    response.put(OidcConstants.RESOURCE_METADATA_RESOURCE, resource);
                }
                // add the authorization_server
                if (authServerUrl != null && !authServerUrl.isBlank()) {
                    JsonArray authorizationServers = new JsonArray();
                    authorizationServers.add(0, authServerUrl);
                    response.put(OidcConstants.RESOURCE_METADATA_AUTHORIZATION_SERVERS, authorizationServers);
                }

                // add the scopes_supported
                if (scopesSupported != null && !scopesSupported.isBlank()) {
                    JsonArray scopesArray = new JsonArray();
                    Arrays.stream(scopesSupported.split("[,\\s]+"))
                            .map(String::trim)
                            .filter(s -> !s.isEmpty())
                            .forEach(scopesArray::add);

                    response.put("scopes_supported", scopesArray);
                }

                LOG.debugf("OAuth Protected Resource response: %s", response.encode());

                context.response()
                        .putHeader("Content-Type", "application/json")
                        .end(response.encode());

                return;

            } catch (Exception e) {
                LOG.error("Error generating OAuth Protected Resource response", e);
                context.response().setStatusCode(500).end();
                return;
            }
        }

        context.next();
    }
}

