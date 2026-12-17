package br.com.obra360.infrastructure.security;

import br.com.obra360.domain.entity.SessaoEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;

/** Issues persistent refresh credentials and persists only their SHA-256 digest. */
@Service
public class SessionRefreshService {
    public static final String COOKIE_NAME = "obra360_refresh";
    private static final int COOKIE_MAX_AGE_SECONDS = 30 * 24 * 60 * 60;
    private final EntityManager em;
    private final br.com.obra360.infrastructure.security.JwtService jwt;
    private final String publicUrl;
    private final SecureRandom random = new SecureRandom();

    public SessionRefreshService(EntityManager em, JwtService jwt, @Value("${APP_PUBLIC_URL:}") String publicUrl) {
        this.em = em;
        this.jwt = jwt;
        this.publicUrl = publicUrl;
    }

    @Transactional
    public String issue(String accessToken) {
        var session = em.find(SessaoEntity.class, jwt.sessionId(accessToken), LockModeType.PESSIMISTIC_WRITE);
        if (session == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return rotate(session);
    }

    @Transactional
    public Renewal renew(String rawToken) {
        if (rawToken == null || rawToken.length() > 100) throw unauthorized();
        var sessions = em.createQuery("select s from SessaoEntity s where s.refreshTokenHash=:hash", SessaoEntity.class)
            .setParameter("hash", digest(rawToken)).setLockMode(LockModeType.PESSIMISTIC_WRITE).setMaxResults(1).getResultList();
        if (sessions.isEmpty()) throw unauthorized();
        SessaoEntity session = sessions.get(0);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (session.getRevogadoEm() != null || session.getRefreshExpiraEm() == null || !session.getRefreshExpiraEm().isAfter(now))
            throw unauthorized();
        UsuarioEntity user = em.find(UsuarioEntity.class, session.getUsuarioId(), LockModeType.PESSIMISTIC_READ);
        if (user == null || !Boolean.TRUE.equals(user.getAtivo()) || user.getEmpresaId() == null ||
            user.getVersaoCredencial() != session.getVersaoCredencial() ||
            (user.getBloqueadoAte() != null && user.getBloqueadoAte().isAfter(now))) throw unauthorized();
        String accessToken = jwt.renew(user, session);
        OffsetDateTime expiry=now.plusSeconds(COOKIE_MAX_AGE_SECONDS);
        session.setRefreshExpiraEm(expiry);
        session.setExpiraEm(expiry);
        return new Renewal(accessToken, rawToken);
    }

    public void writeCookie(HttpServletRequest request, HttpServletResponse response, String value) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(request, value, COOKIE_MAX_AGE_SECONDS).toString());
    }

    public void clearCookie(HttpServletRequest request, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(request, "", 0).toString());
    }

    private ResponseCookie cookie(HttpServletRequest request, String value, int maxAge) {
        boolean secure = request.isSecure() || publicUrl.startsWith("https://");
        return ResponseCookie.from(COOKIE_NAME, value).httpOnly(true).secure(secure).sameSite("Strict")
            .path("/api").maxAge(maxAge).build();
    }

    private String rotate(SessaoEntity session) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        OffsetDateTime expiry = OffsetDateTime.now(ZoneOffset.UTC).plusSeconds(COOKIE_MAX_AGE_SECONDS);
        session.setRefreshTokenHash(digest(raw));
        session.setRefreshExpiraEm(expiry);
        session.setExpiraEm(expiry);
        return raw;
    }

    private String digest(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão expirada. Entre novamente.");
    }

    public record Renewal(String accessToken, String refreshToken) {}
}
