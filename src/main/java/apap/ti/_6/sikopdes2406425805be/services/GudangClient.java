package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangListResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangPelacakanResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangResponseDTO;

import java.util.List;

public interface GudangClient {

    PermintaanGudangResponseDTO buatPermintaan(
            String gudangId,
            String geraiId,
            List<PermintaanGudangItemRequestDTO> items,
            String catatan,
            String diajukanOleh);

    List<PermintaanGudangListResponseDTO> daftarPermintaan(String geraiId, String status);

    PermintaanGudangPelacakanResponseDTO pelacakan(String nomor);
}
