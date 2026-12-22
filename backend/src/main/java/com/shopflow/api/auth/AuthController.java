package com.shopflow.api.auth;
import com.shopflow.api.common.ApiException;
import com.shopflow.api.config.SecurityConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1")
public class AuthController {
    private final AccountRepository accounts; private final PasswordEncoder encoder; private final JwtEncoder jwt;
    private final String dummyHash;
    public AuthController(AccountRepository accounts,PasswordEncoder encoder,JwtEncoder jwt){
        this.accounts=accounts;this.encoder=encoder;this.jwt=jwt;this.dummyHash=encoder.encode(UUID.randomUUID().toString());
    }
    public record Login(@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(max=72) String password){}
    public record User(UUID id,String email,String displayName,Account.Role role){}
    public record Session(String token,Instant expiresAt,User user){}
    public record Invite(@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(max=100) String displayName,@NotBlank @Size(min=12,max=72) String password,@NotNull Account.Role role){}
    static User view(Account a){return new User(a.getId(),a.getEmail(),a.getDisplayName(),a.getRole());}
    @PostMapping("/auth/login") Session login(@Valid @RequestBody Login req){
        if(req.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new ApiException(HttpStatus.UNAUTHORIZED,"Invalid email or password");
        var found=accounts.findByEmail(req.email().trim().toLowerCase(Locale.ROOT));
        if(!encoder.matches(req.password(),found.map(Account::getPasswordHash).orElse(dummyHash)) || found.isEmpty())
            throw new ApiException(HttpStatus.UNAUTHORIZED,"Invalid email or password");
        Account a=found.get(); Instant now=Instant.now(),expiry=now.plusSeconds(3600);
        var claims=JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER).subject(a.getId().toString()).issuedAt(now).expiresAt(expiry).claim("role",a.getRole().name()).build();
        var token=jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
        return new Session(token,expiry,view(a));
    }
    @GetMapping("/auth/me") User me(@AuthenticationPrincipal Jwt principal){
        return view(accounts.findById(UUID.fromString(principal.getSubject())).orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Account unavailable")));
    }
    @PreAuthorize("hasRole('ADMIN')") @GetMapping("/users")
    List<User> users(){return accounts.findAll(org.springframework.data.domain.Sort.by("displayName")).stream().map(AuthController::view).toList();}
    @PreAuthorize("hasRole('ADMIN')") @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED)
    User invite(@Valid @RequestBody Invite req){
        if(req.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new ApiException(HttpStatus.BAD_REQUEST,"Password exceeds 72 UTF-8 bytes");
        return view(accounts.save(new Account(req.email().trim().toLowerCase(Locale.ROOT),req.displayName().trim(),encoder.encode(req.password()),req.role())));
    }
}
