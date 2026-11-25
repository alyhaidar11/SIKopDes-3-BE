package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.LayananDitolakException;
import apap.ti._6.sikopdes2406425805be.exceptions.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class GudangClient {

    private static final Logger log = LoggerFactory.getLogger(GudangClient.class);
    private static final String PESAN_TIDAK_TERSEDIA = "Layanan Gudang sedang tidak tersedia";
    private static final String PREFIKS_TOLAK = "[Gudang] ";

    /** Nama field produk pada item payload KD4. Ubah di sini bila KD4 memakai nama lain (mis. "barangId"). */
    private static final String FIELD_PRODUK = "produkId";
    private static final String FIELD_JUMLAH = "jumlahDiminta";

    private final RestTemplate restTemplate;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final String baseUrl;
    private final String apiKey;

    public GudangClient(
            @Value("${app.services.kd4-url}") String baseUrl,
            @Value("${app.security.api-key}") String apiKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.restTemplate = new RestTemplate(factory);
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
    }

    public PermintaanGudangResponseDTO buatPermintaan(
            String gudangId,
            String geraiId,
            List<PermintaanGudangItemRequestDTO> items,
            String catatan,
            String diajukanOleh) {

        List<Map<String, Object>> itemPayload = new ArrayList<>();
        for (PermintaanGudangItemRequestDTO item : items) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put(FIELD_PRODUK, item.produkId());
            m.put(FIELD_JUMLAH, item.jumlahDiminta());
            itemPayload.add(m);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("gudangId", gudangId);
        payload.put("geraiId", geraiId);
        payload.put("items", itemPayload);
        payload.put("catatan", catatan);
        payload.put("diajukanOleh", diajukanOleh);

        JsonNode body = kirim(URI.create(baseUrl + "/api/internal/permintaan-gerai"), HttpMethod.POST, payload);
        JsonNode data = body.hasNonNull("data") ? body.get("data") : body;

        String nomor = teks(data, "nomor");
        if (nomor == null) {
            log.warn("Response KD4 tidak memuat nomor permintaan: {}", body);
            throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
        }
        return new PermintaanGudangResponseDTO(teks(data, "id"), nomor, teks(data, "status"));
    }

    private JsonNode kirim(URI uri, HttpMethod method, Object payload) {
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
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().isSameCodeAs(HttpStatus.UNAUTHORIZED)
                    || e.getStatusCode().isSameCodeAs(HttpStatus.FORBIDDEN)) {
                log.error("KD4 menolak API key untuk {} {}", method, uri);
                throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
            }
            throw new LayananDitolakException(PREFIKS_TOLAK + pesanDari(e));
        } catch (RestClientException e) {
            log.warn("Gagal memanggil KD4 {} {}: {}", method, uri, e.getMessage());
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