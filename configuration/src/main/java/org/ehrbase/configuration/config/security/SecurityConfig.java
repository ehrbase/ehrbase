/*
 * Copyright (c) 2024 vitasystems GmbH.
 *
 * This file is part of project EHRbase
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.ehrbase.configuration.config.security;

import static org.ehrbase.configuration.config.security.SecurityProperties.AccessType;
import static org.ehrbase.rest.ehrscape.controller.BaseController.API_ECIS_CONTEXT_PATH_WITH_VERSION;
import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.pathPattern;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import java.util.Arrays;
import java.util.List;
import org.ehrbase.configuration.config.security.SecurityProperties.AuthTypes;
import org.ehrbase.rest.BaseController;
import org.ehrbase.rest.openehr.experimental.ItemTagController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.autoconfigure.endpoint.web.WebEndpointProperties;
import org.springframework.boot.actuate.context.ShutdownEndpoint;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

/**
 * Common Security config interface that allows to secure the spring actuator endpoints in common way between basic-auth
 * and oauth2 authentication.
 */
public abstract sealed class SecurityConfig permits SecurityConfigNoOp, SecurityConfigBasicAuth, SecurityConfigOAuth2 {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    /**
     * Spring boot actuator properties
     */
    protected final WebEndpointProperties webEndpointProperties;
    /**
     * Extended property on spring actuator config that defines who can access the management endpoint.
     */
    @Value("${management.endpoints.web.access:ADMIN_ONLY}")
    protected SecurityProperties.AccessType managementEndpointsAccessType;

    @Value(BaseController.ADMIN_API_CONTEXT_PATH)
    private String adminApiContextPath;

    @Value(BaseController.API_CONTEXT_PATH)
    private String openehrApiContextPath;

    @Value(ItemTagController.TAGS_CONTEXT_PATH)
    private String tagsContextPath;

    protected SecurityConfig(WebEndpointProperties webEndpointProperties) {
        this.webEndpointProperties = webEndpointProperties;
    }

    @SuppressWarnings("java:S6218") // only carries parameters, it is never compared or printed
    protected record SecurityConfigParams(
            Class<? extends Filter> authFilterClass,
            AuthTypes authType,
            String[] adminRoles,
            String[] openEhrRoles,
            String[] mgmtRoles,
            String[] basicAccessRequestsRoles,
            List<SecurityProperties.EndpointAuthorization> additionalAuthorizations) {}

    protected abstract SecurityConfigParams securityConfigParams();

    protected HttpSecurity configureHttpSecurity(HttpSecurity http) throws Exception {
        SecurityConfigParams params = securityConfigParams();
        return http.addFilterBefore(new SecurityFilter(), params.authFilterClass())
                .authorizeHttpRequests(auth -> {

                    // Permit dispatcher types forward and error
                    auth = auth.dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR)
                            .permitAll();
                    // Permit welcome page and img
                    auth = auth.requestMatchers("/", "/img/**").permitAll();
                    // secure /rest/admin/** so that only admins can access it
                    auth = requestMatcherWithRoles(auth, adminApiContextPath + "/**", params.adminRoles());
                    // secure openehr endpoints
                    auth = requestMatcherWithRoles(auth, openehrApiContextPath + "/**", params.openEhrRoles());
                    auth = requestMatcherWithRoles(auth, tagsContextPath + "/**", params.openEhrRoles());
                    auth = requestMatcherWithRoles(
                            auth, API_ECIS_CONTEXT_PATH_WITH_VERSION + "/**", params.openEhrRoles());

                    auth = applyAdditionalAuthorizations(auth, params);

                    // secure /management/**
                    auth = configureManagementEndpointAccess(auth, params.adminRoles(), params.mgmtRoles());
                    // secure all other requests using either user and/or admin roles
                    auth.anyRequest().hasAnyRole(params.basicAccessRequestsRoles());
                })
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    }

    private static AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry
            requestMatcherWithRoles(
                    AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth,
                    String pattern,
                    String... roles) {
        return auth.requestMatchers(pathPattern(pattern)).hasAnyRole(roles);
    }

    /**
     * Configures management endpoints access
     */
    protected AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry
            configureManagementEndpointAccess(
                    AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth,
                    String[] adminRoles,
                    String[] privateMgmtRoles) {

        logger.info("Management endpoint access type {}", managementEndpointsAccessType);

        var endpointRequestMatcher = EndpointRequest.toAnyEndpoint();

        return switch (managementEndpointsAccessType) {
            // management endpoints are locked behind an authorization
            // and are only available for users with an admin role
            case AccessType.ADMIN_ONLY ->
                auth.requestMatchers(endpointRequestMatcher).hasAnyRole(adminRoles);
            // management endpoints are locked behind an authorization
            // and are only available for users with a management role
            // (or, if not configured, an admin role)
            case AccessType.PRIVATE ->
                auth.requestMatchers(endpointRequestMatcher).hasAnyRole(privateMgmtRoles);
            // management endpoints can be accessed without an authorization
            case AccessType.PUBLIC ->
                auth.requestMatchers(endpointRequestMatcher.excluding(ShutdownEndpoint.class))
                        .permitAll();
        };
    }

    /**
     * Applies the rules for the given authentication type. Each matching rule secures its path pattern behind the
     * configured roles. The list can be shared across auth chains, rules for other auth types are ignored.
     * The {@link SecurityProperties.EndpointAuthorization#ADMIN} and
     * {@link SecurityProperties.EndpointAuthorization#USER} keywords are replaced with the admin/user role names
     * of the authentication type.
     */
    protected AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry
            applyAdditionalAuthorizations(
                    AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth,
                    SecurityConfigParams params) {

        for (SecurityProperties.EndpointAuthorization rule : params.additionalAuthorizations()) {
            if (rule.authType() == null || rule.authType() == params.authType()) {
                auth = requestMatcherWithRoles(auth, rule.pathPattern(), resolveRoles(rule.roles(), params));
            }
        }
        return auth;
    }

    private static String[] resolveRoles(List<String> roles, SecurityConfigParams params) {
        return roles.stream()
                .map(role -> switch (role) {
                    case SecurityProperties.EndpointAuthorization.ADMIN -> params.adminRoles();
                    case SecurityProperties.EndpointAuthorization.USER -> params.openEhrRoles();
                    default -> new String[] {role};
                })
                .flatMap(Arrays::stream)
                .distinct()
                .toArray(String[]::new);
    }
}
