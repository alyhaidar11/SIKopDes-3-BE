package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangResponseDTO;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangListItemDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangListResponseDTO;
import org.springframework.web.util.UriComponentsBuilder;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangPelacakanResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.ResourceNotFoundException;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class RestGudangClient implements GudangClient {

    private static final Logger log = LoggerFactory.getLogger(GudangClient.class);
    private static final String PESAN_TIDAK_TERSEDIA = "Layanan Gudang sedang tidak tersedia";
    private static final String PREFIKS_TOLAK = "[Gudang] ";

    private static final String FIELD_PRODUK = "produkId";
    private static final String FIELD_JUMLAH = "jumlahDiminta";

    private final RestTemplate restTemplate;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final String baseUrl;
    private final String apiKey;

    @Autowired
    public RestGudangClient(
            @Value("${app.services.kd4-url}") String baseUrl,
            @Value("${app.security.api-key}") String apiKey) {
        this(baseUrl, apiKey, createRestTemplate());
    }

    RestGudangClient(String baseUrl, String apiKey, RestTemplate restTemplate) {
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
        return kirim(uri, method, payload, false);
    }

    private JsonNode kirim(URI uri, HttpMethod method, Object payload, boolean notFoundJadi404) {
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
            if (notFoundJadi404 && e.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                throw new ResourceNotFoundException("Permintaan tidak ditemukan");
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

        public List<PermintaanGudangListResponseDTO> daftarPermintaan(String geraiId, String status) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(baseUrl + "/api/internal/permintaan-gerai")
                .queryParam("geraiId", geraiId);
        String filter = (status == null || status.isBlank()) ? null : status.trim();
        if (filter != null) {
            builder.queryParam("status", filter);
        }
        URI uri = builder.build().encode().toUri();

        JsonNode body = kirim(uri, HttpMethod.GET, null);
        JsonNode data = body.hasNonNull("data") ? body.get("data") : body;
        if (data.isObject() && data.hasNonNull("content")) {
            data = data.get("content");
        }
        if (!data.isArray()) {
            log.warn("Response daftar permintaan KD4 bukan array: {}", body);
            throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
        }

        Map<String, JsonNode> header = new LinkedHashMap<>();
        Map<String, List<JsonNode>> itemNodes = new LinkedHashMap<>();
        for (JsonNode row : data) {
            String nomor = teks(row, "nomor");
            if (nomor == null) {
                continue;
            }
            if (filter != null && !filter.equalsIgnoreCase(teks(row, "status"))) {
                continue;
            }
            header.putIfAbsent(nomor, row);
            List<JsonNode> list = itemNodes.computeIfAbsent(nomor, k -> new ArrayList<>());
            JsonNode nested = row.get("items");
            if (nested != null && nested.isArray()) {
                nested.forEach(list::add);
            } else if (row.hasNonNull("namaProduk") || row.hasNonNull("produk")) {
                list.add(row); 
            }
        }

        List<PermintaanGudangListResponseDTO> hasil = new ArrayList<>();
        for (Map.Entry<String, JsonNode> e : header.entrySet()) {
            JsonNode h = e.getValue();
            JsonNode kirim = h.get("pengiriman"); 
            boolean adaKirim = kirim != null && kirim.isObject();

            String statusKirim = adaKirim ? teks(kirim, "status") : teks(h, "statusPengiriman");
            String nomorKirim = adaKirim ? teks(kirim, "nomor") : teks(h, "nomorPengiriman");

            List<PermintaanGudangListItemDTO> items = itemNodes.get(e.getKey()).stream()
                    .map(this::petakanItem)
                    .toList();

            hasil.add(new PermintaanGudangListResponseDTO(
                    e.getKey(),
                    namaGudang(h.get("gudang")),
                    items,
                    teks(h, "status"),
                    statusKirim,
                    nomorKirim,
                    teks(h, "tanggal")));
        }
        return hasil;
    }

    private PermintaanGudangListItemDTO petakanItem(JsonNode r) {
        String nama = teks(r, "namaProduk");
        if (nama == null) {
            JsonNode p = r.get("produk");
            nama = (p != null && p.isObject()) ? teks(p, "nama") : teks(r, "produk");
        }
        return new PermintaanGudangListItemDTO(nama, angka(r, "jumlahDiminta"), angka(r, "jumlahDisetujui"));
    }

    private String namaGudang(JsonNode g) {
        if (g == null || g.isNull()) {
            return null;
        }
        return g.isObject() ? teks(g, "nama") : g.asString();
    }

    private Integer angka(JsonNode node, String field) {
        JsonNode v = node == null ? null : node.get(field);
        return v == null || v.isNull() ? null : v.asInt();
    }

    public PermintaanGudangPelacakanResponseDTO pelacakan(String nomor) {
        URI uri = UriComponentsBuilder
                .fromUriString(baseUrl + "/api/internal/permintaan-gerai/{nomor}/pelacakan")
                .buildAndExpand(nomor).encode().toUri();

        JsonNode body = kirim(uri, HttpMethod.GET, null, true);
        JsonNode d = body.hasNonNull("data") ? body.get("data") : body;
        if (!d.isObject()) {
            log.warn("Response pelacakan KD4 tidak valid: {}", body);
            throw new ServiceUnavailableException(PESAN_TIDAK_TERSEDIA);
        }

        JsonNode trip = d.get("trip");
        JsonNode kurir = d.get("kurir");
        JsonNode pengiriman = d.get("pengiriman");
        boolean adaTrip = trip != null && trip.isObject();
        boolean adaKurir = kurir != null && kurir.isObject();
        boolean adaKirim = pengiriman != null && pengiriman.isObject();

        String statusPermintaan = pertama(d, "statusPermintaan", "status");
        String statusPengiriman = pertama(d, "statusPengiriman");
        if (statusPengiriman == null && adaKirim) statusPengiriman = teks(pengiriman, "status");

        String nomorTrip = pertama(d, "nomorTrip");
        if (nomorTrip == null && adaTrip) nomorTrip = pertama(trip, "nomor", "kode");

        String namaKurir = pertama(d, "namaKurir");
        if (namaKurir == null && adaKurir) namaKurir = teks(kurir, "nama");
        if (namaKurir == null && adaTrip && trip.get("kurir") != null && trip.get("kurir").isObject()) {
            namaKurir = teks(trip.get("kurir"), "nama");
        }

        Integer urutan = angka(d, "urutanDalamTrip");
        if (urutan == null && adaKirim) urutan = angka(pengiriman, "urutanDalamTrip");

        Integer jumlahGerai = angka(d, "jumlahGeraiDalamTrip");
        if (jumlahGerai == null) jumlahGerai = angka(d, "jumlahGerai");

        String estimasi = pertama(d, "estimasiTiba");
        if (estimasi == null && adaKirim) estimasi = teks(pengiriman, "estimasiTiba");

        return new PermintaanGudangPelacakanResponseDTO(
                pertama(d, "nomor") != null ? pertama(d, "nomor") : nomor,
                statusPermintaan, statusPengiriman, nomorTrip, namaKurir,
                urutan, jumlahGerai, estimasi);
    }

    private String pertama(JsonNode node, String... fields) {
        for (String f : fields) {
            String v = teks(node, f);
            if (v != null) return v;
        }
        return null;
    }
}