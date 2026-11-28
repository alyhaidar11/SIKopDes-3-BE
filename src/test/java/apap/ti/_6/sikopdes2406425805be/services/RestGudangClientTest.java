package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.LayananDitolakException;
import apap.ti._6.sikopdes2406425805be.exceptions.ResourceNotFoundException;
import apap.ti._6.sikopdes2406425805be.exceptions.ServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestGudangClientTest {

    @Mock
    private RestTemplate restTemplate;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private RestGudangClient client;

    @BeforeEach
    void setUp() {
        client = new RestGudangClient("http://gudang.test/", "secret-key", restTemplate);
    }

    @Test
    void createsRequestWithApiKeyAndMapsWrappedResponse() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json(
                        "{\"data\":{\"id\":\"PG-1\",\"nomor\":\"REQ-1\",\"status\":\"DIAJUKAN\"}}")));

        var result = client.buatPermintaan(
                "GDG-1", "GRI-1",
                List.of(new PermintaanGudangItemRequestDTO("BRG-1", 4)),
                "catatan", "operator");

        assertEquals("PG-1", result.id());
        assertEquals("REQ-1", result.nomor());
        assertEquals("DIAJUKAN", result.status());

        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<HttpEntity> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).exchange(uri.capture(), eq(HttpMethod.POST), request.capture(), eq(JsonNode.class));
        assertEquals(URI.create("http://gudang.test/api/internal/permintaan-gerai"), uri.getValue());
        assertEquals("secret-key", request.getValue().getHeaders().getFirst("X-API-KEY"));
        assertEquals(MediaType.APPLICATION_JSON, request.getValue().getHeaders().getContentType());
        Map<?, ?> payload = (Map<?, ?>) request.getValue().getBody();
        assertEquals("GDG-1", payload.get("gudangId"));
        assertEquals("GRI-1", payload.get("geraiId"));
        assertEquals("catatan", payload.get("catatan"));
        assertEquals("operator", payload.get("diajukanOleh"));
        Map<?, ?> item = (Map<?, ?>) ((List<?>) payload.get("items")).get(0);
        assertEquals("BRG-1", item.get("produkId"));
        assertEquals(4, item.get("jumlahDiminta"));
    }

    @Test
    void defaultConstructorCreatesConfiguredHttpClientWithoutCallingTheService() {
        assertDoesNotThrow(() -> new RestGudangClient("http://gudang.test/", "secret-key"));
    }

    @Test
    void acceptsResponseWithoutEnvelopeAndRejectsResponseMissingRequestNumber() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"id\":\"PG-2\",\"nomor\":\"REQ-2\"}")));
        assertEquals("REQ-2", client.buatPermintaan("GDG-1", "GRI-1", List.of(), null, "operator").nomor());

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"data\":{\"id\":\"PG-3\"}}")));
        assertThrows(ServiceUnavailableException.class,
                () -> client.buatPermintaan("GDG-1", "GRI-1", List.of(), null, "operator"));
    }

    @Test
    void mapsUnauthorizedAndForbiddenResponsesToServiceUnavailable() {
        for (HttpStatus status : List.of(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN)) {
            when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                    .thenThrow(httpError(status, ""));

            assertThrows(ServiceUnavailableException.class,
                    () -> client.buatPermintaan("GDG-1", "GRI-1", List.of(), null, "operator"));
        }
    }

    @Test
    void mapsOtherClientErrorsToWarehouseRejectionAndUsesFallbackMessage() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.BAD_REQUEST, "{\"message\":\"stok tidak cukup\"}"));
        LayananDitolakException withMessage = assertThrows(LayananDitolakException.class,
                () -> client.buatPermintaan("GDG-1", "GRI-1", List.of(), null, "operator"));
        assertEquals("[Gudang] stok tidak cukup", withMessage.getMessage());

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.BAD_REQUEST, "bukan json"));
        LayananDitolakException fallback = assertThrows(LayananDitolakException.class,
                () -> client.buatPermintaan("GDG-1", "GRI-1", List.of(), null, "operator"));
        assertEquals("[Gudang] Permintaan ditolak (400)", fallback.getMessage());
    }

    @Test
    void mapsTransportErrorsAndInvalidHttpResponsesToServiceUnavailable() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(new ResourceAccessException("offline"));
        assertThrows(ServiceUnavailableException.class,
                () -> client.buatPermintaan("GDG-1", "GRI-1", List.of(), null, "operator"));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(json("{}")));
        assertThrows(ServiceUnavailableException.class,
                () -> client.buatPermintaan("GDG-1", "GRI-1", List.of(), null, "operator"));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<JsonNode>((JsonNode) null, HttpStatus.OK));
        assertThrows(ServiceUnavailableException.class,
                () -> client.buatPermintaan("GDG-1", "GRI-1", List.of(), null, "operator"));
    }

    @Test
    void listsGroupedRequestsAndSupportsNestedAndFlatItemShapes() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("""
                        {"data":{"content":[
                          {"nomor":"REQ-1","status":"DISETUJUI","tanggal":"2026-01-01",
                           "gudang":{"nama":"Gudang Pusat"},
                           "pengiriman":{"status":"DIKIRIM","nomor":"KIR-1"},
                           "items":[
                             {"namaProduk":"Beras","jumlahDiminta":4,"jumlahDisetujui":3},
                             {"produk":{"nama":"Gula"},"jumlahDiminta":2,"jumlahDisetujui":2}]},
                          {"nomor":"REQ-1","status":"DISETUJUI","namaProduk":"Minyak",
                           "jumlahDiminta":1,"jumlahDisetujui":null},
                          {"nomor":"REQ-2","status":"DITOLAK","items":[]},
                          {"status":"DISETUJUI","namaProduk":"tanpa nomor"}
                        ]}}""")));

        var result = client.daftarPermintaan("GRI-1", " DISETUJUI ");

        assertEquals(1, result.size());
        var request = result.get(0);
        assertEquals("REQ-1", request.nomor());
        assertEquals("Gudang Pusat", request.gudang());
        assertEquals("DIKIRIM", request.statusPengiriman());
        assertEquals("KIR-1", request.nomorPengiriman());
        assertEquals(3, request.items().size());
        assertEquals("Beras", request.items().get(0).namaProduk());
        assertEquals("Gula", request.items().get(1).namaProduk());
        assertEquals("Minyak", request.items().get(2).namaProduk());
        assertNull(request.items().get(2).jumlahDisetujui());

        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate).exchange(uri.capture(), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class));
        assertEquals("http://gudang.test/api/internal/permintaan-gerai?geraiId=GRI-1&status=DISETUJUI",
                uri.getValue().toString());
    }

    @Test
    void supportsUnfilteredArrayAndRejectsNonArrayListResponses() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json(
                        "[{\"nomor\":\"REQ-2\",\"gudang\":\"Gudang Cabang\",\"status\":\"DIPROSES\","
                                + "\"statusPengiriman\":\"MENUNGGU\",\"nomorPengiriman\":\"KIR-2\","
                                + "\"produk\":\"Tepung\",\"jumlahDiminta\":null},"
                                + "{\"nomor\":\"REQ-3\"}]")));
        var result = client.daftarPermintaan("GRI-2", null);
        assertEquals(2, result.size());
        assertEquals("Gudang Cabang", result.get(0).gudang());
        assertEquals("MENUNGGU", result.get(0).statusPengiriman());
        assertNull(result.get(0).items().get(0).jumlahDiminta());
        assertNull(result.get(1).gudang());

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"data\":{\"unexpected\":true}}")));
        assertThrows(ServiceUnavailableException.class, () -> client.daftarPermintaan("GRI-2", null));
    }

    @Test
    void mapsTrackingDataFromNestedShipmentAndTrip() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("""
                        {"data":{"nomor":"REQ-3","statusPermintaan":"DISETUJUI",
                         "pengiriman":{"status":"DALAM_PERJALANAN","urutanDalamTrip":2,
                           "estimasiTiba":"2026-01-02T09:00:00"},
                         "trip":{"nomor":"TRIP-1","kurir":{"nama":"Budi"}},
                         "jumlahGerai":5}}""")));

        var result = client.pelacakan("REQ-3");

        assertEquals("REQ-3", result.nomor());
        assertEquals("DISETUJUI", result.statusPermintaan());
        assertEquals("DALAM_PERJALANAN", result.statusPengiriman());
        assertEquals("TRIP-1", result.nomorTrip());
        assertEquals("Budi", result.namaKurir());
        assertEquals(2, result.urutanDalamTrip());
        assertEquals(5, result.jumlahGeraiDalamTrip());
        assertEquals("2026-01-02T09:00:00", result.estimasiTiba());
    }

    @Test
    void trackingUsesDirectFieldsAndReturnsRequestNumberWhenResponseOmitsIt() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("""
                        {"status":"MENUNGGU","nomorTrip":"TRIP-2","namaKurir":"Ani",
                         "urutanDalamTrip":1,"jumlahGeraiDalamTrip":2,"estimasiTiba":"segera"}""")));

        var result = client.pelacakan("REQ-4");

        assertEquals("REQ-4", result.nomor());
        assertEquals("MENUNGGU", result.statusPermintaan());
        assertEquals("TRIP-2", result.nomorTrip());
        assertEquals("Ani", result.namaKurir());
        assertEquals(1, result.urutanDalamTrip());
        assertEquals(2, result.jumlahGeraiDalamTrip());
        assertEquals("segera", result.estimasiTiba());

        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate).exchange(uri.capture(), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class));
        assertEquals("http://gudang.test/api/internal/permintaan-gerai/REQ-4/pelacakan",
                uri.getValue().toString());
    }

    @Test
    void trackingMapsNotFoundAndMalformedResponses() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.NOT_FOUND, ""));
        assertThrows(ResourceNotFoundException.class, () -> client.pelacakan("REQ-5"));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("[]")));
        assertThrows(ServiceUnavailableException.class, () -> client.pelacakan("REQ-5"));
    }

    private JsonNode json(String body) {
        try {
            return jsonMapper.readTree(body);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private HttpClientErrorException httpError(HttpStatus status, String body) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY,
                body.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }
}
