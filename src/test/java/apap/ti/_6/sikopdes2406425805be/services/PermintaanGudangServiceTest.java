package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangListResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangPelacakanResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.exceptions.ForbiddenException;
import apap.ti._6.sikopdes2406425805be.models.Gerai;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import apap.ti._6.sikopdes2406425805be.security.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermintaanGudangServiceTest {

    @Mock
    private GeraiService geraiService;
    @Mock
    private ProdukService produkService;
    @Mock
    private GudangClient gudangClient;
    @InjectMocks
    private PermintaanGudangService service;

    @Test
    void rejectsDuplicateProductsBeforeCallingOtherServices() {
        var item = new PermintaanGudangItemRequestDTO("BRG0001", 2);
        var request = new PermintaanGudangCreateRequestDTO(
                " GRI0001 ", " GDG0001 ", List.of(item, item), null);
        var user = new AuthUser("1", "kasir", "Kasir", Role.KASIR, null, "GRI0001", null);

        assertThrows(BadRequestException.class, () -> service.ajukan(request, user));
        verifyNoInteractions(geraiService, produkService, gudangClient);
    }

    @Test
    void submitsTrimmedRequestToMockedWarehouseClient() {
        when(gudangClient.buatPermintaan(
                eq("GDG0001"), eq("GRI0001"),
                eq(List.of(new PermintaanGudangItemRequestDTO("BRG0001", 2))),
                eq("catatan"), eq("kasir")))
                .thenReturn(new PermintaanGudangResponseDTO("1", "REQ-1", "DIAJUKAN"));

        var result = service.ajukan(new PermintaanGudangCreateRequestDTO(
                        " GRI0001 ", " GDG0001 ",
                        List.of(new PermintaanGudangItemRequestDTO(" BRG0001 ", 2)), " catatan "),
                new AuthUser("1", "kasir", "Kasir", Role.KASIR, null, "GRI0001", null));

        assertEquals("REQ-1", result.nomor());
        verify(geraiService).getGeraiAktifById("GRI0001");
        verify(produkService).getProdukAktifById("BRG0001");
        verify(gudangClient).buatPermintaan(anyString(), anyString(), anyList(), any(), anyString());
    }

    @Test
    void daftarNormalizesBlankStatusAndRequiresAnActiveStore() {
        when(gudangClient.daftarPermintaan("GRI0001", null)).thenReturn(List.of());

        assertEquals(List.of(), service.daftar("GRI0001", "  "));

        verify(geraiService).getGeraiAktifById("GRI0001");
        verify(gudangClient).daftarPermintaan("GRI0001", null);
    }

    @Test
    void lacakRejectsCashierWithoutStoreScope() {
        assertThrows(ForbiddenException.class, () -> service.lacak("REQ-1", null, true));
        verifyNoInteractions(gudangClient);
    }

    @Test
    void lacakChecksOwnershipBeforeCallingTrackingClient() {
        when(gudangClient.daftarPermintaan("GRI0001", null)).thenReturn(List.of(
                new PermintaanGudangListResponseDTO("REQ-1", null, List.of(),
                        "DISETUJUI", null, null, null)));
        when(gudangClient.pelacakan("REQ-1"))
                .thenReturn(new PermintaanGudangPelacakanResponseDTO(
                        "REQ-1", "DISETUJUI", null, null, null, null, null, null));

        var result = service.lacak(" REQ-1 ", "GRI0001", true);

        assertEquals("REQ-1", result.nomor());
        verify(gudangClient).pelacakan("REQ-1");
    }
}
