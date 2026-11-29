package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaRefDTO;
import apap.ti._6.sikopdes2406425805be.dto.common.BatchIdsRequestDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.ResourceNotFoundException;
import apap.ti._6.sikopdes2406425805be.exceptions.ServiceUnavailableException;
import tools.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class RestKeanggotaClient implements KeanggotaClient {

    private static final Logger log = LoggerFactory.getLogger(KeanggotaClient.class);
    private static final String PESAN_TIDAK_TERSEDIA = "Layanan Keanggotaan sedang tidak tersedia";

    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final String apiKey;

    @Autowired
    public RestKeanggotaClient(
            @Value("${app.services.kd1-url}") String baseUrl,
            @Value("${app.security.api-key}") String apiKey) {
        this(baseUrl, apiKey, createRestTemplate());
    }

    RestKeanggotaClient(String baseUrl, String apiKey, RestTemplate restTemplate) {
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

    /** GET /api/internal/anggota?search=... */
    public List<AnggotaRefDTO> cari(String search) {
        return cari(search, null);
    }

    /** GET /api/internal/anggota?search=...&aktif=... */
    public List<AnggotaRefDTO> cari(String search, Boolean aktif) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl + "/api/internal/anggota")
                .queryParamIfPresent("search", Optional.ofNullable(search))
                .queryParamIfPresent("aktif", Optional.ofNullable(aktif))
                .build()
                .encode()
                .toUri();
        return parseDaftar(kirim(uri, HttpMethod.GET, null, false));
    }

    public Map<String, AnggotaRefDTO> batch(Collection<String> ids) {
        Map<String, AnggotaRefDTO> hasil = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return hasil;
        }
        URI uri = URI.create(baseUrl + "/api/internal/anggota/batch");
        JsonNode body = kirim(uri, HttpMethod.POST, new BatchIdsRequestDTO(new ArrayList<>(ids)), false);
        for (AnggotaRefDTO anggota : parseDaftar(body)) {
            if (anggota.getId() != null) {
                hasil.put(anggota.getId(), anggota);
            }
        }
        return hasil;
    }

    public AnggotaRefDTO detail(String anggotaId) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .pathSegment("api", "internal", "anggota", anggotaId)
                .build()
                .encode()
                .toUri();

        JsonNode body = kirim(uri, HttpMethod.GET, null, true);
        if (body == null) {
            throw new ResourceNotFoundException(
                    "Anggota dengan id " + anggotaId + " tidak ditemukan. "
                    + "Jika sesuai, proses transaksi sebagai pembeli umum tanpa memilih Anggota");
        }
        JsonNode data = body.hasNonNull("data") ? body.get("data") : body;
        return toRef(data);
    }

    private JsonNode kirim(URI uri, HttpMethod method, Object payload, boolean izinkan404) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-API-KEY", apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);
        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    uri, method, new HttpEntity<>(payload, headers), JsonNode.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
            }
            return response.getBody();
        } catch (HttpClientErrorException.NotFound e) {
            if (izinkan404) {
                return null;
            }
            log.warn("KD1 membalas 404 untuk {} {}", method, uri);
            throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
        } catch (RestClientException e) {
            log.warn("Gagal memanggil KD1 {} {}: {}", method, uri, e.getMessage());
            throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
        }
    }

    private List<AnggotaRefDTO> parseDaftar(JsonNode body) {
        JsonNode data = body.has("data") ? body.get("data") : body;
        if (data == null || !data.isArray()) {
            throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
        }
        List<AnggotaRefDTO> hasil = new ArrayList<>();
        for (JsonNode node : data) {
            hasil.add(toRef(node));
        }
        return hasil;
    }

    private AnggotaRefDTO toRef(JsonNode node) {
        return new AnggotaRefDTO(
                teks(node, "id"),
                teks(node, "nomorAnggota"),
                teks(node, "nama"),
                teks(node, "statusKeanggotaan"));
    }

    private String teks(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }

}