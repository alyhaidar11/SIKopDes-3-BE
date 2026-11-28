package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.exceptions.LayananDitolakException;
import apap.ti._6.sikopdes2406425805be.exceptions.ServiceUnavailableException;
import apap.ti._6.sikopdes2406425805be.services.TagihanClient.HasilKoreksi;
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
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestTagihanClientTest {

    @Mock
    private RestTemplate restTemplate;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private RestTagihanClient client;

    @BeforeEach
    void setUp() {
        client = new RestTagihanClient("http://tagihan.test/", "api-key", restTemplate);
    }

    @Test
    void defaultConstructorBuildsHttpClientWithoutCallingTagihanService() {
        assertDoesNotThrow(() -> new RestTagihanClient("http://tagihan.test/", "api-key"));
    }

    @Test
    void createsClaimAndSendsExpectedPayloadAndHeaders() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"data\":{\"klaimId\":\"CLM-1\"}}")));
        LocalDateTime date = LocalDateTime.of(2026, 11, 28, 12, 30, 45);

        String claimId = client.buatKlaim(
                "ANG-1", 125_000L, date, "SEMBAKO", "pembelian", "TRX-1");

        assertEquals("CLM-1", claimId);
        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<HttpEntity> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).exchange(uri.capture(), eq(HttpMethod.POST), request.capture(), eq(JsonNode.class));
        assertEquals(URI.create("http://tagihan.test/api/internal/klaim"), uri.getValue());
        assertEquals("api-key", request.getValue().getHeaders().getFirst("X-API-KEY"));
        assertEquals(MediaType.APPLICATION_JSON, request.getValue().getHeaders().getContentType());
        Map<?, ?> payload = (Map<?, ?>) request.getValue().getBody();
        assertEquals("ANG-1", payload.get("anggotaId"));
        assertEquals(125_000L, payload.get("nominal"));
        assertEquals("2026-11-28T12:30:45", payload.get("tanggalTransaksi"));
        assertEquals("SEMBAKO", payload.get("kategori"));
        assertEquals("pembelian", payload.get("keterangan"));
        assertEquals("TRX-1", payload.get("referensiId"));
    }

    @Test
    void supportsClaimIdFallbackAndRejectsResponseWithoutId() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"id\":\"CLM-2\"}")));
        assertEquals("CLM-2", client.buatKlaim(
                "ANG-1", 1L, LocalDateTime.now(), "SEMBAKO", null, "TRX-2"));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"data\":{\"klaimId\":null,\"id\":null}}")));
        assertThrows(ServiceUnavailableException.class, () -> client.buatKlaim(
                "ANG-1", 1L, LocalDateTime.now(), "SEMBAKO", null, "TRX-3"));
    }

    @Test
    void correctionReadsEachSupportedResponseIdField() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"data\":{\"id\":\"KOR-1\"}}")));
        HasilKoreksi first = client.koreksiKlaim("CLM-1", 200L, "RTR-1");
        assertEquals(new HasilKoreksi("KOR-1", false), first);

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"koreksiId\":\"KOR-2\"}")));
        HasilKoreksi second = client.koreksiKlaim("CLM-1", 200L, "RTR-2");
        assertEquals(new HasilKoreksi("KOR-2", false), second);

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"koreksiKlaimId\":\"KOR-3\"}")));
        HasilKoreksi third = client.koreksiKlaim("CLM-1", 200L, "RTR-3");
        assertEquals(new HasilKoreksi("KOR-3", false), third);
    }

    @Test
    void correctionSendsExpectedPathAndPayload() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"id\":\"KOR-1\"}")));

        client.koreksiKlaim("CLM-1", 250L, "RTR-1");

        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<HttpEntity> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).exchange(uri.capture(), eq(HttpMethod.POST), request.capture(), eq(JsonNode.class));
        assertEquals(URI.create("http://tagihan.test/api/internal/klaim/CLM-1/koreksi"), uri.getValue());
        Map<?, ?> payload = (Map<?, ?>) request.getValue().getBody();
        assertEquals(250L, payload.get("nominal"));
        assertEquals("RTR-1", payload.get("referensiId"));
    }

    @Test
    void mapsPaidClaimConflictToSuccessfulPaidCorrectionResult() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.CONFLICT,
                        "{\"code\":\"KLAIM_LUNAS\",\"message\":\"Klaim telah lunas\"}"));

        HasilKoreksi result = client.koreksiKlaim("CLM-1", 100L, "RTR-1");

        assertNull(result.koreksiId());
        assertTrue(result.klaimLunas());
    }

    @Test
    void nestedPaidClaimExceptionPreservesItsMessageAndType() {
        var exception = new RestTagihanClient.KlaimLunasException("tagihan sudah lunas");

        assertTrue(exception instanceof LayananDitolakException);
        assertEquals("tagihan sudah lunas", exception.getMessage());
    }

    @Test
    void cancelsCorrectionWithReasonAndExpectedUri() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{}")));

        assertDoesNotThrow(() -> client.batalkanKoreksi("KOR-1", "alasan"));

        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<HttpEntity> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).exchange(uri.capture(), eq(HttpMethod.POST), request.capture(), eq(JsonNode.class));
        assertEquals(URI.create("http://tagihan.test/api/internal/koreksi-klaim/KOR-1/batal"), uri.getValue());
        assertEquals("alasan", ((Map<?, ?>) request.getValue().getBody()).get("alasan"));
    }

    @Test
    void cancelsClaimAndRewritesRejectionThatReferencesAnInvoice() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.BAD_REQUEST,
                        "{\"message\":\"Klaim masuk tagihan INV-2026-1\"}"));

        LayananDitolakException exception = assertThrows(LayananDitolakException.class,
                () -> client.batalkanKlaim("CLM-1", "batal"));

        assertEquals("Klaim sudah masuk tagihan INV-2026-1; keluarkan dari tagihan terlebih dahulu",
                exception.getMessage());
    }

    @Test
    void preservesOtherClaimCancellationRejections() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.BAD_REQUEST, "{\"message\":\"alasan tidak valid\"}"));

        LayananDitolakException exception = assertThrows(LayananDitolakException.class,
                () -> client.batalkanKlaim("CLM-1", "batal"));

        assertEquals("[Tagihan] alasan tidak valid", exception.getMessage());
    }

    @Test
    void mapsCredentialRejectionsAndOtherHttpErrors() {
        for (HttpStatus status : new HttpStatus[]{HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN}) {
            when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                    .thenThrow(httpError(status, ""));
            assertThrows(ServiceUnavailableException.class, () -> client.buatKlaim(
                    "ANG-1", 1L, LocalDateTime.now(), "SEMBAKO", null, "TRX-1"));
        }

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.BAD_REQUEST, "{\"message\":\"ditolak\"}"));
        LayananDitolakException rejected = assertThrows(LayananDitolakException.class,
                () -> client.buatKlaim("ANG-1", 1L, LocalDateTime.now(), "SEMBAKO", null, "TRX-1"));
        assertEquals("[Tagihan] ditolak", rejected.getMessage());
    }

    @Test
    void mapsTransportAndInvalidResponsesToServiceUnavailable() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(new ResourceAccessException("offline"));
        assertThrows(ServiceUnavailableException.class, () -> client.buatKlaim(
                "ANG-1", 1L, LocalDateTime.now(), "SEMBAKO", null, "TRX-1"));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(json("{}")));
        assertThrows(ServiceUnavailableException.class, () -> client.batalkanKoreksi("KOR-1", "alasan"));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<JsonNode>((JsonNode) null, HttpStatus.OK));
        assertThrows(ServiceUnavailableException.class, () -> client.batalkanKlaim("CLM-1", "alasan"));
    }

    @Test
    void usesFallbackMessageWhenRejectionBodyIsInvalidOrBlank() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.BAD_REQUEST, "not json"));
        LayananDitolakException invalidJson = assertThrows(LayananDitolakException.class,
                () -> client.batalkanKoreksi("KOR-1", "alasan"));
        assertEquals("[Tagihan] Permintaan ditolak (400)", invalidJson.getMessage());

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.BAD_REQUEST, "{\"message\":\"  \"}"));
        LayananDitolakException blankMessage = assertThrows(LayananDitolakException.class,
                () -> client.batalkanKoreksi("KOR-1", "alasan"));
        assertEquals("[Tagihan] Permintaan ditolak (400)", blankMessage.getMessage());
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
