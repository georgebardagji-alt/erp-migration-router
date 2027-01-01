package com.bardaghji.erpmigration.authvalidator;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Called by nginx before every request (auth_request): 204 lets the request through, 401 and 403 refuse it.
 * The scope is chosen by nginx, per route; only nginx can reach this service.
 */
@RestController
class ValidationController {

    @GetMapping("/validate")
    ResponseEntity<Void> validate(JwtAuthenticationToken token, @RequestHeader("X-Required-Scope") String scope) {
        // Spring turns each value of the "scope" claim into an authority named SCOPE_<value>
        if (!token.getAuthorities().contains(new SimpleGrantedAuthority("SCOPE_" + scope))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        // azp: the client that asked Keycloak for the token
        return ResponseEntity.noContent()
                .header("X-Client-Id", token.getToken().getClaimAsString("azp"))
                .build();
    }
}
