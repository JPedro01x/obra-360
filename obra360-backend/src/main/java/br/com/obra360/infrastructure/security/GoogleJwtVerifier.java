package br.com.obra360.infrastructure.security;

import br.com.obra360.application.service.IntegrationConfig;
import br.com.obra360.application.port.out.VerificarIdentidadeGooglePort;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
@Service @RequiredArgsConstructor
public class GoogleJwtVerifier implements VerificarIdentidadeGooglePort {
    private final IntegrationConfig config;
    private volatile JwtDecoder decoder;
    public boolean available(){return config.has("GOOGLE_CLIENT_ID");}
    private synchronized JwtDecoder decoder(){
        if(decoder==null){var factory=new SimpleClientHttpRequestFactory();factory.setConnectTimeout(5000);factory.setReadTimeout(5000);
            var verifier=NimbusJwtDecoder.withJwkSetUri(config.endpoint(config.get("GOOGLE_JWKS_URL","https://www.googleapis.com/oauth2/v3/certs")).toString()).jwsAlgorithm(SignatureAlgorithm.RS256).restOperations(new RestTemplate(factory)).build();
            OAuth2TokenValidator<Jwt> audience=jwt->jwt.getAudience().contains(config.get("GOOGLE_CLIENT_ID"))?OAuth2TokenValidatorResult.success():OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
            verifier.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer("https://accounts.google.com"),audience));decoder=verifier;
        }return decoder;
    }
    @Override
    public Identidade verify(String credential,String nonce){
        config.require(available(),"Login Google");if(nonce==null||!nonce.matches("[A-Za-z0-9_-]{43}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Inicie novamente a autenticação Google.");
        try{Jwt jwt=decoder().decode(credential);String claim=jwt.getClaimAsString("nonce");
            if(claim==null||!MessageDigest.isEqual(nonce.getBytes(StandardCharsets.UTF_8),claim.getBytes(StandardCharsets.UTF_8))||!Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))||jwt.getSubject()==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Identidade Google inválida.");return new Identidade(jwt.getSubject(), jwt.getClaimAsString("email"));
        }catch(JwtException ex){throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Identidade Google inválida.");}
    }
}
