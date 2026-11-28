package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.exceptions.LayananDitolakException;
import apap.ti._6.sikopdes2406425805be.exceptions.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RestTagihanClient implements TagihanClient {

    private static final Logger log = LoggerFactory.getLogger(TagihanClient.class);
    private static final String PESAN_TIDAK_TERSEDIA = "Layanan Tagihan sedang tidak tersedia";
    private static final String PREFIKS_TOLAK = "[Tagihan] ";
    private static final Pattern POLA_TAGIHAN = Pattern.compile("(?i)tagihan\\s+([A-Za-z0-9-]+)");

    private final RestTemplate restTemplate;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final String baseUrl;
    private final String apiKey;

    @Autowired
    public RestTagihanClient(
            @Value("${app.services.kd5-url}") String baseUrl,
            @Value("${app.security.api-key}") String apiKey) {
        this(baseUrl, apiKey, createRestTemplate());
    }

    RestTagihanClient(String baseUrl, String apiKey, RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
    }

    private static RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        return new RestTemplate(factory);
    }

    public String buatKlaim(String anggotaId, long nominal, LocalDateTime tanggalTransaksi,
                            String kategori, String keterangan, String referensiId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("anggotaId", anggotaId);
        payload.put("nominal", nominal);
        payload.put("tanggalTransaksi", tanggalTransaksi.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        payload.put("kategori", kategori);
        payload.put("keterangan", keterangan);
        payload.put("referensiId", referensiId);

        JsonNode body = kirim(URI.create(baseUrl + "/api/internal/klaim"), payload);
        JsonNode data = body.hasNonNull("data") ? body.get("data") : body;
        String klaimId = teks(data, "klaimId");
        if (klaimId == null) {
            klaimId = teks(data, "id");
        }
        if (klaimId == null) {
            log.warn("Response KD5 tidak memuat klaimId: {}", body);
            throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
        }
        return klaimId;
    }

    public static class KlaimLunasException extends LayananDitolakException {
        public KlaimLunasException(String pesan) { super(pesan); }
    }

    public HasilKoreksi koreksiKlaim(String klaimId, long nominal, String referensiId) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment("api", "internal", "klaim", klaimId, "koreksi")
                .build().encode().toUri();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nominal", nominal);
        payload.put("referensiId", referensiId);
        try {
            JsonNode body = kirim(uri, payload);
            JsonNode data = body.hasNonNull("data") ? body.get("data") : body;
            String id = teks(data, "id");
            if (id == null) id = teks(data, "koreksiId");
            if (id == null) id = teks(data, "koreksiKlaimId");
            if (id == null) {
                log.warn("Response koreksi KD5 tidak memuat id: {}", body);
                throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
            }
            return new HasilKoreksi(id, false);
        } catch (KlaimLunasException e) {
            return new HasilKoreksi(null, true);
        }
    }

    public void batalkanKoreksi(String koreksiId, String alasan) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment("api", "internal", "koreksi-klaim", koreksiId, "batal")
                .build().encode().toUri();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("alasan", alasan);
        kirim(uri, payload);
    }

    public void batalkanKlaim(String klaimId, String alasan) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment("api", "internal", "klaim", klaimId, "batal")
                .build().encode().toUri();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("alasan", alasan);
        try {
            kirim(uri, payload);
        } catch (LayananDitolakException e) {
            String pesan = e.getMessage() == null ? "" : e.getMessage();
            if (pesan.toLowerCase().contains("tagih")) {
                Matcher m = POLA_TAGIHAN.matcher(pesan.substring(PREFIKS_TOLAK.length() <= pesan.length() ? PREFIKS_TOLAK.length() : 0));
                if (m.find()) {
                    throw new LayananDitolakException("Klaim sudah masuk tagihan " + m.group(1)
                            + "; keluarkan dari tagihan terlebih dahulu");
                }
            }
            throw e;
        }
    }

    private JsonNode kirim(URI uri, Object payload) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);
        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    uri, HttpMethod.POST, new HttpEntity<>(payload, headers), JsonNode.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
            }
            return response.getBody();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().isSameCodeAs(HttpStatus.UNAUTHORIZED)
                    || e.getStatusCode().isSameCodeAs(HttpStatus.FORBIDDEN)) {
                log.error("KD5 menolak API key untuk POST {}", uri);
                throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
            }
            if (e.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT)
                    && e.getResponseBodyAsString() != null
                    && e.getResponseBodyAsString().contains("KLAIM_LUNAS")) {
                throw new KlaimLunasException(PREFIKS_TOLAK + pesanDari(e));
            }
            throw new LayananDitolakException(PREFIKS_TOLAK + pesanDari(e));
        } catch (RestClientException e) {
            log.warn("Gagal memanggil KD5 POST {}: {}", uri, e.getMessage());
            throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
        }
    }

    private String pesanDari(HttpClientErrorException e) {
        try {
            JsonNode node = jsonMapper.readTree(e.getResponseBodyAsString());
            String message = teks(node, "message");
            if (message != null && !message.isBlank()) {
                return message;
            }
        } catch (Exception ignored) {
        }
        return "Permintaan ditolak (" + e.getStatusCode().value() + ")";
    }

    private String teks(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }
}