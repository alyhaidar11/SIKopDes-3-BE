package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaRefDTO;
import apap.ti._6.sikopdes2406425805be.services.KeanggotaClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnggotaControllerTest {

    @Mock
    private KeanggotaClient keanggotaClient;

    @Test
    void forwardsSearchAndActiveFilterToKd1Client() {
        AnggotaRefDTO anggota = new AnggotaRefDTO("ANG-1", "N-1", "Ani", "AKTIF");
        when(keanggotaClient.cari("Ani", true)).thenReturn(List.of(anggota));

        var response = new AnggotaController(keanggotaClient).getAll("Ani", true);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(List.of(anggota), response.getBody().data());
        verify(keanggotaClient).cari("Ani", true);
    }
}
