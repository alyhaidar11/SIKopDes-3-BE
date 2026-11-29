package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaRefDTO;
import apap.ti._6.sikopdes2406425805be.dto.common.BatchIdsRequestDTO;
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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestKeanggotaClientTest {

    @Mock
    private RestTemplate restTemplate;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private RestKeanggotaClient client;

    @BeforeEach
    void setUp() {
        client = new RestKeanggotaClient("http://keanggotaan.test/", "api-key", restTemplate);
    }

    @Test
    void defaultConstructorBuildsHttpClientWithoutCallingKeanggotaanService() {
        assertDoesNotThrow(() -> new RestKeanggotaClient("http://keanggotaan.test/", "api-key"));
    }

    @Test
    void searchesWithEncodedQueryAndMapsWrappedAndDirectArrays() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json(
                        "{\"data\":[{\"id\":\"ANG-1\",\"nomorAnggota\":\"N-1\",\"nama\":\"Ani\","
                                + "\"statusKeanggotaan\":\"AKTIF\"}]}")));

        List<AnggotaRefDTO> result = client.cari("Ani & Budi");

        assertEquals(1, result.size());
        assertEquals("ANG-1", result.get(0).getId());
        assertEquals("N-1", result.get(0).getNomorAnggota());
        assertEquals("Ani", result.get(0).getNama());
        assertEquals("AKTIF", result.get(0).getStatusKeanggotaan());
        assertRequest("http://keanggotaan.test/api/internal/anggota?search=Ani%20%26%20Budi", HttpMethod.GET, null);

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("[{\"id\":\"ANG-2\",\"nama\":\"Budi\"}]")));
        List<AnggotaRefDTO> direct = client.cari("Budi");
        assertEquals(1, direct.size());
        assertEquals("ANG-2", direct.get(0).getId());
        assertNull(direct.get(0).getNomorAnggota());
    }

    @Test
    void forwardsActiveFilterToKd1InternalEndpoint() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"data\":[]}")));

        assertEquals(List.of(), client.cari("Ani", true));

        assertRequest(
                "http://keanggotaan.test/api/internal/anggota?search=Ani&aktif=true",
                HttpMethod.GET,
                null);
    }

    @Test
    void batchReturnsEmptyWithoutRequestForNullOrEmptyIds() {
        assertEquals(Map.of(), client.batch(null));
        assertEquals(Map.of(), client.batch(List.of()));
        verify(restTemplate, never()).exchange(any(URI.class), any(HttpMethod.class), any(HttpEntity.class),
                eq(JsonNode.class));
    }

    @Test
    void batchMapsOnlyEntriesWithIdsAndSendsIdsAsPayload() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json(
                        "{\"data\":[{\"id\":\"ANG-1\",\"nama\":\"Ani\"},{\"nama\":\"tanpa id\"}]}")));

        Map<String, AnggotaRefDTO> result = client.batch(List.of("ANG-1", "ANG-2"));

        assertEquals(1, result.size());
        assertEquals("Ani", result.get("ANG-1").getNama());
        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<HttpEntity> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).exchange(uri.capture(), eq(HttpMethod.POST), request.capture(), eq(JsonNode.class));
        assertEquals(URI.create("http://keanggotaan.test/api/internal/anggota/batch"), uri.getValue());
        assertEquals(List.of("ANG-1", "ANG-2"),
                ((BatchIdsRequestDTO) request.getValue().getBody()).ids());
        assertHeaders(request.getValue());
    }

    @Test
    void detailMapsWrappedAndDirectResponsesAndEncodesPathSegment() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json(
                        "{\"data\":{\"id\":\"ANG/1\",\"nomorAnggota\":\"N-1\",\"nama\":\"Ani\","
                                + "\"statusKeanggotaan\":\"AKTIF\"}}")));

        AnggotaRefDTO result = client.detail("ANG/1");

        assertEquals("ANG/1", result.getId());
        assertEquals("N-1", result.getNomorAnggota());
        assertEquals("Ani", result.getNama());
        assertEquals("AKTIF", result.getStatusKeanggotaan());
        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        verify(restTemplate).exchange(uri.capture(), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class));
        assertEquals("http://keanggotaan.test/api/internal/anggota/ANG%2F1", uri.getValue().toString());

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"id\":\"ANG-2\",\"nama\":null}")));
        AnggotaRefDTO direct = client.detail("ANG-2");
        assertEquals("ANG-2", direct.getId());
        assertNull(direct.getNama());
    }

    @Test
    void detailMapsNotFoundToResourceNotFound() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.NOT_FOUND));

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> client.detail("ANG-404"));

        assertTrue(exception.getMessage().contains("ANG-404"));
    }

    @Test
    void mapsUnexpectedNotFoundAndOtherHttpOrTransportErrorsToServiceUnavailable() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.NOT_FOUND));
        assertThrows(ServiceUnavailableException.class, () -> client.cari("Ani"));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(httpError(HttpStatus.BAD_REQUEST));
        assertThrows(ServiceUnavailableException.class, () -> client.batch(List.of("ANG-1")));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenThrow(new ResourceAccessException("offline"));
        assertThrows(ServiceUnavailableException.class, () -> client.detail("ANG-1"));
    }

    @Test
    void rejectsNonSuccessfulNullAndNonArrayResponses() {
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(json("{}")));
        assertThrows(ServiceUnavailableException.class, () -> client.cari("Ani"));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(new ResponseEntity<JsonNode>((JsonNode) null, HttpStatus.OK));
        assertThrows(ServiceUnavailableException.class, () -> client.cari("Ani"));

        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(JsonNode.class)))
                .thenReturn(ResponseEntity.ok(json("{\"data\":{\"id\":\"ANG-1\"}}")));
        assertThrows(ServiceUnavailableException.class, () -> client.cari("Ani"));
    }

    private void assertRequest(String expectedUri, HttpMethod method, Object expectedBody) {
        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<HttpEntity> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).exchange(uri.capture(), eq(method), request.capture(), eq(JsonNode.class));
        assertEquals(expectedUri, uri.getValue().toString());
        assertHeaders(request.getValue());
        assertEquals(expectedBody, request.getValue().getBody());
    }

    private void assertHeaders(HttpEntity<?> request) {
        assertEquals("api-key", request.getHeaders().getFirst("X-API-KEY"));
        assertEquals(MediaType.APPLICATION_JSON, request.getHeaders().getContentType());
    }

    private JsonNode json(String body) {
        try {
            return jsonMapper.readTree(body);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private HttpClientErrorException httpError(HttpStatus status) {
        return HttpClientErrorException.create(
                status, status.getReasonPhrase(), HttpHeaders.EMPTY,
                new byte[0], StandardCharsets.UTF_8);
    }
}
