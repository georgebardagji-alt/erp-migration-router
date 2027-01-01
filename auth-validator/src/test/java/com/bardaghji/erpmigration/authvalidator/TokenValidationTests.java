package com.bardaghji.erpmigration.authvalidator;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

/** Sends really signed tokens over HTTP. A small local server publishes the public key, as Keycloak does. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TokenValidationTests {

    private static final RSAKey KEYCLOAK_KEY = newKey();
    private static final HttpServer KEYCLOAK = startKeyServer();

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void keycloakAddress(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
                () -> "http://localhost:" + KEYCLOAK.getAddress().getPort() + "/certs");
    }

    @AfterAll
    static void stopKeyServer() {
        KEYCLOAK.stop(0);
    }

    @Test
    void validToken_returns204AndTheClientId() throws Exception {
        HttpResponse<Void> response = validate(sign(validClaims().build(), KEYCLOAK_KEY));

        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(response.headers().firstValue("X-Client-Id")).contains("wms-client");
    }

    @Test
    void missingScope_returns403() throws Exception {
        JWTClaimsSet claims = validClaims().claim("scope", "reconciliation.read").build();

        assertThat(validate(sign(claims, KEYCLOAK_KEY)).statusCode()).isEqualTo(403);
    }

    @Test
    void noToken_returns401() throws Exception {
        assertThat(validate(null).statusCode()).isEqualTo(401);
    }

    @Test
    void tokenSignedWithAnotherKey_returns401() throws Exception {
        assertThat(validate(sign(validClaims().build(), newKey())).statusCode()).isEqualTo(401);
    }

    @Test
    void expiredToken_returns401() throws Exception {
        // More than the 60 seconds of clock difference that Spring accepts
        JWTClaimsSet claims = validClaims().expirationTime(Date.from(Instant.now().minusSeconds(120))).build();

        assertThat(validate(sign(claims, KEYCLOAK_KEY)).statusCode()).isEqualTo(401);
    }

    @Test
    void tokenFromAnotherRealm_returns401() throws Exception {
        JWTClaimsSet claims = validClaims().issuer("http://localhost:8180/realms/other").build();

        assertThat(validate(sign(claims, KEYCLOAK_KEY)).statusCode()).isEqualTo(401);
    }

    @Test
    void tokenForAnotherApi_returns401() throws Exception {
        JWTClaimsSet claims = validClaims().audience("other-api").build();

        assertThat(validate(sign(claims, KEYCLOAK_KEY)).statusCode()).isEqualTo(401);
    }

    private static JWTClaimsSet.Builder validClaims() {
        return new JWTClaimsSet.Builder()
                .issuer("http://localhost:8180/realms/erp-migration")
                .audience("erp-migration-api")
                .claim("azp", "wms-client")
                .claim("scope", "orders.read")
                .expirationTime(Date.from(Instant.now().plusSeconds(300)));
    }

    private HttpResponse<Void> validate(String token) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/validate"))
                .header("X-Required-Scope", "orders.read");
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.discarding());
        }
    }

    private static String sign(JWTClaimsSet claims, RSAKey key) throws JOSEException {
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEYCLOAK_KEY.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    private static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("test-key").generate();
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static HttpServer startKeyServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            byte[] keys = new JWKSet(KEYCLOAK_KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            server.createContext("/certs", exchange -> {
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, keys.length);
                exchange.getResponseBody().write(keys);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
