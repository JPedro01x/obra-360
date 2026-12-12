package br.com.obra360.infrastructure.integration;

import br.com.obra360.application.port.out.SefazConsultaPort;
import br.com.obra360.application.usecase.ConsultarSefaz;
import br.com.obra360.application.service.IntegrationConfig;
import br.com.obra360.application.service.BoundedHttpBody;
import java.io.ByteArrayInputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

@Component
public class SefazConsultaHttpAdapter implements SefazConsultaPort {
    private static final String NFE_NAMESPACE = "http://www.portalfiscal.inf.br/nfe";
    private final IntegrationConfig config;

    public SefazConsultaHttpAdapter(IntegrationConfig config) { this.config = config; }

    @Override public boolean disponivel() {
        return config.enabled("SEFAZ_ENABLED") && config.has("SEFAZ_URL", "SEFAZ_A1_PATH", "SEFAZ_A1_PASSWORD", "SEFAZ_EMPRESA_ID");
    }

    @Override public boolean pertenceAEmpresa(Long empresaId) {
        return empresaId != null && String.valueOf(empresaId).equals(config.get("SEFAZ_EMPRESA_ID"));
    }

    @Override public Map<String, String> consultar(String key) {
        String environment = config.get("SEFAZ_AMBIENTE", "2");
        if (!Set.of("1", "2").contains(environment)) throw indisponivel();
        try {
            char[] password = config.secret("SEFAZ_A1_PASSWORD").toCharArray();
            SSLContext ssl = SSLContext.getInstance("TLS");
            try {
                KeyStore store = KeyStore.getInstance("PKCS12");
                try (var file = Files.newInputStream(Path.of(config.get("SEFAZ_A1_PATH")))) { store.load(file, password); }
                KeyManagerFactory keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
                keys.init(store, password); ssl.init(keys.getKeyManagers(), null, new SecureRandom());
            } finally { Arrays.fill(password, '\0'); }
            var client = HttpClient.newBuilder().sslContext(ssl).connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NEVER).build();
            var request = HttpRequest.newBuilder(config.endpoint(config.get("SEFAZ_URL"))).timeout(Duration.ofSeconds(25))
                .header("Content-Type", "application/soap+xml; charset=utf-8; action=\"http://www.portalfiscal.inf.br/nfe/wsdl/NFeConsultaProtocolo4/nfeConsultaNF\"")
                .POST(HttpRequest.BodyPublishers.ofString(envelope(key, environment))).build();
            var response = client.send(request, BoundedHttpBody.handler());
            if (response.statusCode() != 200) throw new IllegalStateException();
            return parse(response.body(), key, environment);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt(); throw indisponivel();
        } catch (Exception ex) { throw indisponivel(); }
    }

    public static String envelope(String key, String environment) {
        if (key == null || !key.matches("[0-9]{44}") || !Set.of("1", "2").contains(environment)) throw new IllegalArgumentException();
        return "<soap12:Envelope xmlns:soap12=\"http://www.w3.org/2003/05/soap-envelope\"><soap12:Body><nfeDadosMsg xmlns=\"http://www.portalfiscal.inf.br/nfe/wsdl/NFeConsultaProtocolo4\"><consSitNFe xmlns=\"http://www.portalfiscal.inf.br/nfe\" versao=\"4.00\"><tpAmb>"
            + environment + "</tpAmb><xServ>CONSULTAR</xServ><chNFe>" + key
            + "</chNFe></consSitNFe></nfeDadosMsg></soap12:Body></soap12:Envelope>";
    }

    public static Map<String, String> parse(String xml, String key, String environment) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance(); factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, ""); factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var document = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        Node root = document.getElementsByTagNameNS(NFE_NAMESPACE, "retConsSitNFe").item(0);
        if (root == null) throw new IllegalArgumentException();
        Map<String, String> data = new HashMap<>();
        for (Node child = root.getFirstChild(); child != null; child = child.getNextSibling())
            if (child.getNodeType() == Node.ELEMENT_NODE) data.put(child.getLocalName(), child.getTextContent());
        if (!key.equals(data.get("chNFe")) || !environment.equals(data.get("tpAmb")) || !data.containsKey("cStat")) throw new IllegalArgumentException();
        var protocol = ((Element) root).getElementsByTagNameNS(NFE_NAMESPACE, "nProt");
        return Map.of("chave", key, "ambiente", environment, "codigo", data.get("cStat"),
            "motivo", data.getOrDefault("xMotivo", ""), "protocolo", protocol.getLength() > 0 ? protocol.item(0).getTextContent() : "");
    }

    private static ConsultarSefaz.Falha indisponivel() {
        return new ConsultarSefaz.Falha(ConsultarSefaz.Codigo.INDISPONIVEL,
            "Não foi possível concluir a consulta fiscal. Verifique certificado, endpoint e disponibilidade da SEFAZ.");
    }
}
