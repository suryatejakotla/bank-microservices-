package com.bankapplicationmicroservices.api_gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.ReactiveAuthorizationManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authorization.AuthorizationContext;
import org.springframework.security.web.server.util.matcher.PathPatternParserServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.util.CollectionUtils;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Configuration
@EnableWebFluxSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${jwt.secret}")
    private String secret;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder() {
        var key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusReactiveJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }
    @Bean
    public Converter<Jwt, Mono<JwtAuthenticationToken>> jwtAuthConverter() {
        return (Jwt jwt) -> {
            // Extract roles claim
            List<String> roles = jwt.getClaimAsStringList("roles");

            // Use CollectionUtils to handle null/empty collections safely
            if (CollectionUtils.isEmpty(roles)) {
                Map<String, Object> realmAccess = jwt.getClaim("realm_access");

                // Using  ObjectUtils for generic null check on map object
                if (!ObjectUtils.isEmpty(realmAccess)) {
                    Object ra = realmAccess.get("roles");

                    if (ra instanceof Collection<?> c && !CollectionUtils.isEmpty(c)) {
                        roles = c.stream()
                                .filter(String.class::isInstance)
                                .map(String.class::cast)
                                .toList();
                    }
                }
            }
            // If still empty, assign an empty list
            if (CollectionUtils.isEmpty(roles)) {
                roles = List.of();
            }

            // Map roles to authorities
            var authorities = roles.stream()
                    .map(r -> r.startsWith("ROLE_") ? r : "ROLE_" + r)
                    .map(SimpleGrantedAuthority::new)
                    .toList();

            // Extract username safely using StringUtils and ObjectUtils
            String name = jwt.getClaimAsString("userId");

            if (!StringUtils.hasText(name)) name = jwt.getSubject();
            if (!StringUtils.hasText(name)) name = jwt.getClaimAsString("preferred_username");

            // Fallback default username check using ObjectUtils (covers null or empty)
            if (ObjectUtils.isEmpty(name)) name = "user";

            return Mono.just(new JwtAuthenticationToken(jwt, authorities, name));
        };
    }

    @Bean
    public SecurityWebFilterChain security(ServerHttpSecurity http,
                                           Converter<Jwt, Mono<JwtAuthenticationToken>> converter) {

        // matchers
        var getCustomerById = new PathPatternParserServerWebExchangeMatcher(
                "/customer-service/customers/{id}", HttpMethod.GET);

        var updateCustomer = new PathPatternParserServerWebExchangeMatcher(
                "/customer-service/customers/{id}/update", HttpMethod.PUT);

        var deleteCustomer = new PathPatternParserServerWebExchangeMatcher(
                "/customer-service/customers/{id}/delete", HttpMethod.DELETE);

        var createCustomer = new PathPatternParserServerWebExchangeMatcher(
                "/customer-service/customers/create/{id}", HttpMethod.POST);

        var getAccountsByCustomerQuery = new PathPatternParserServerWebExchangeMatcher(
                "/bank-service/accounts", HttpMethod.GET);

        var getAccountsByCustomerQuerySlash = new PathPatternParserServerWebExchangeMatcher(
                "/bank-service/accounts/", HttpMethod.GET);

        var getAccountByIdWithCustomer = new PathPatternParserServerWebExchangeMatcher(
                "/bank-service/accounts/{id}", HttpMethod.GET);

        var getBalance = new PathPatternParserServerWebExchangeMatcher(
                "/bank-service/accounts/{id}/balance", HttpMethod.GET);

        var withdraw = new PathPatternParserServerWebExchangeMatcher(
                "/bank-service/accounts/{id}/withdraw", HttpMethod.PUT);

        var deposit = new PathPatternParserServerWebExchangeMatcher(
                "/bank-service/accounts/{id}/deposit", HttpMethod.PUT);

        var createAccount = new PathPatternParserServerWebExchangeMatcher(
                "/bank-service/accounts/create", HttpMethod.POST);

        var updateAccount = new PathPatternParserServerWebExchangeMatcher(
                "/bank-service/accounts/{id}/update", HttpMethod.PUT);

        var deleteAccount = new PathPatternParserServerWebExchangeMatcher(
                "/bank-service/accounts/{id}/delete", HttpMethod.DELETE);

        var getTransactionsAll = new PathPatternParserServerWebExchangeMatcher(
                "/transaction-service/trans/all", HttpMethod.GET);

        var getTransactionsForAccount = new PathPatternParserServerWebExchangeMatcher(
                "/transaction-service/trans/all", HttpMethod.GET);

        var getTransactionById = new PathPatternParserServerWebExchangeMatcher(
                "/transaction-service/trans/{id}", HttpMethod.GET);
        var getTransactionsByAccount = new PathPatternParserServerWebExchangeMatcher(
                "/transaction-service/trans/account/{accountId}", HttpMethod.GET);

        http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable);

        http.authorizeExchange(ex -> ex
                // auth endpoints open
                .pathMatchers("/auth/**").permitAll()
                        .matchers(getTransactionsByAccount).access(ownsByAccountId(getTransactionsByAccount, "accountId"))
                // CUSTOMER endpoints: admin-only create/update/delete
                .matchers(createCustomer).hasRole("ADMIN")
                .matchers(updateCustomer).hasRole("ADMIN")
                .matchers(deleteCustomer).hasRole("ADMIN")

                // customer read: owner OR admin
                .matchers(getCustomerById).access(ownsByPathVar(getCustomerById, "id"))
                .pathMatchers(HttpMethod.GET, "/customer-service/customers/all").hasRole("ADMIN")
                .pathMatchers("/customer-service/**").authenticated()

                // BANK/ACCOUNTS endpoints
                // Admin-only for creating/updating/deleting accounts
                .matchers(createAccount).hasRole("ADMIN")
                .matchers(updateAccount).hasRole("ADMIN")
                .matchers(deleteAccount).hasRole("ADMIN")
                .pathMatchers(HttpMethod.GET, "/bank-service/accounts/all").hasRole("ADMIN")
                .pathMatchers(HttpMethod.GET, "/bank-service/accounts/**").hasRole("ADMIN") // admin fallback for any other GETs not matched below

                // user-scoped operations (require customerId query param and owner or admin)
                .matchers(getAccountsByCustomerQuery).access(ownsByQueryParam("customerId"))
                .matchers(getAccountsByCustomerQuerySlash).access(ownsByQueryParam("customerId"))
                .matchers(getAccountByIdWithCustomer).access(ownsByQueryParam("customerId"))
                .matchers(getBalance).access(ownsByQueryParam("customerId"))
                .matchers(withdraw).access(ownsByQueryParam("customerId"))
                .matchers(deposit).access(ownsByQueryParam("customerId"))


                        .matchers(getTransactionsAll).hasRole("ADMIN")

// User can view only their own account transactions (based on query param)
                        .matchers(getTransactionsForAccount).access(ownsByQueryParam("customerId"))

// Get transaction by id: allow admin or owner
                        .matchers(getTransactionById).access(ownsByQueryParam("customerId"))
                // TRANSACTIONS
                .pathMatchers(HttpMethod.GET, "/transaction-service/trans/all").hasRole("ADMIN")
                .pathMatchers(HttpMethod.GET, "/transaction-service/trans/**").hasAnyRole("USER","ADMIN")
                        .pathMatchers(HttpMethod.GET, "/transaction-service/trans/account/**").hasAnyRole("USER","ADMIN")
                .pathMatchers(HttpMethod.POST,   "/transaction-service/**").hasAnyRole("USER","ADMIN")
                .pathMatchers(HttpMethod.PUT,    "/transaction-service/**").hasAnyRole("USER","ADMIN")
                .pathMatchers(HttpMethod.DELETE, "/transaction-service/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/transaction-service/trans/transfer").hasAnyRole("USER","ADMIN")
                        .pathMatchers(HttpMethod.POST, "/transaction-service/trans/create").hasRole("ADMIN")
                .pathMatchers("/transaction-service/**").authenticated()

                .anyExchange().authenticated()
        );

        http.oauth2ResourceServer(oauth -> oauth.jwt(j -> j.jwtAuthenticationConverter(converter)));

        return http.build();
    }

    private ReactiveAuthorizationManager<AuthorizationContext> ownsByPathVar(
            ServerWebExchangeMatcher matcher, String varName) {

        return (authentication, context) ->
                matcher.matches(context.getExchange())
                        .flatMap(match -> {
                            if (!match.isMatch()) return Mono.just(new AuthorizationDecision(false));
                            String requestedId = Objects.toString(match.getVariables().get(varName), null);
                            return authentication
                                    .map(auth -> new AuthorizationDecision(isAdmin(auth) || idsEqual(auth, requestedId)))
                                    .defaultIfEmpty(new AuthorizationDecision(false));
                        });
    }

    private ReactiveAuthorizationManager<AuthorizationContext> ownsByQueryParam(String param) {
        return (authentication, context) -> {
            String requestedId = context.getExchange().getRequest().getQueryParams().getFirst(param);
            return authentication.map(auth -> {
                if (isAdmin(auth)) return new AuthorizationDecision(true);
                return new AuthorizationDecision(requestedId != null && idsEqual(auth, requestedId));
            }).defaultIfEmpty(new AuthorizationDecision(false));
        };
    }
    private ReactiveAuthorizationManager<AuthorizationContext> ownsByAccountId(
            ServerWebExchangeMatcher matcher, String varName) {

        return (authentication, context) ->
                matcher.matches(context.getExchange())
                        .flatMap(match -> {
                            if (!match.isMatch()) return Mono.just(new AuthorizationDecision(false));

                            String requestedAccountId = Objects.toString(match.getVariables().get(varName), null);

                            return authentication.map(auth -> {
                                if (isAdmin(auth)) return new AuthorizationDecision(true);

                                if (!(auth instanceof JwtAuthenticationToken token)) {
                                    return new AuthorizationDecision(false);
                                }

                                // The JWT contains the userId
                                String userId = token.getToken().getClaimAsString("userId");
                                if (userId == null || userId.isBlank()) return new AuthorizationDecision(false);

                                // Now check if this account belongs to that user
                                // You can use a simple rule: accountId prefix or remote check
                                // But we’ll call bank-service if needed (see Option B for details)
                                return new AuthorizationDecision(isUserAccount(userId, requestedAccountId));
                            }).defaultIfEmpty(new AuthorizationDecision(false));
                        });
    }



    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private boolean idsEqual(Authentication auth, String requestedId) {
        if (!(auth instanceof JwtAuthenticationToken token)) return false;
        if (requestedId == null) return false;
        String userId = token.getToken().getClaimAsString("userId");
        if (userId == null || userId.isBlank()) userId = token.getName();
        return requestedId.equals(userId);
    }
    private boolean isUserAccount(String userId, String accountId) {
        try {
            Long uid = Long.parseLong(userId);
            Long accId = Long.parseLong(accountId);
            return Objects.equals(uid, accId);
        } catch (Exception e) {
            return false;
        }
    }
}
