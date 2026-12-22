package com.shopflow.api.config;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.util.Base64;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
@Configuration @EnableMethodSecurity
public class SecurityConfig {
    public static final String ISSUER="shopflow";
    @Bean SecretKey jwtKey(@Value("${shopflow.jwt-secret}") String secret) {
        byte[] decoded;
        try {decoded=Base64.getDecoder().decode(secret);} catch(IllegalArgumentException e){throw new IllegalStateException("JWT_SECRET must be base64");}
        if(decoded.length<32) throw new IllegalStateException("JWT_SECRET requires at least 32 random bytes");
        return new SecretKeySpec(decoded,"HmacSHA256");
    }
    @Bean JwtEncoder jwtEncoder(SecretKey key){return new NimbusJwtEncoder(new ImmutableSecret<>(key));}
    @Bean JwtDecoder jwtDecoder(SecretKey key){
        var decoder=NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
    @Bean CorsConfigurationSource cors(@Value("${shopflow.cors-origins}") List<String> origins){
        var c=new CorsConfiguration(); c.setAllowedOrigins(origins);
        c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization","Content-Type")); c.setMaxAge(3600L);
        var source=new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/api/**",c); return source;
    }
    @Bean SecurityFilterChain security(HttpSecurity http, CorsConfigurationSource cors) throws Exception {
        var converter=new JwtGrantedAuthoritiesConverter(); converter.setAuthoritiesClaimName("role"); converter.setAuthorityPrefix("ROLE_");
        var auth=new JwtAuthenticationConverter(); auth.setJwtGrantedAuthoritiesConverter(converter);
        return http.csrf(c->c.disable()).cors(c->c.configurationSource(cors))
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a->a.requestMatchers("/actuator/health","/api/v1/auth/login").permitAll().anyRequest().authenticated())
            .oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(auth))).build();
    }
}
