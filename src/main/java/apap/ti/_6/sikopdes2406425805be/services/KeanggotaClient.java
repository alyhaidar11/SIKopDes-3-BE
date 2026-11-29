package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaRefDTO;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface KeanggotaClient {

    List<AnggotaRefDTO> cari(String search);

    default List<AnggotaRefDTO> cari(String search, Boolean aktif) {
        return cari(search);
    }

    Map<String, AnggotaRefDTO> batch(Collection<String> ids);

    AnggotaRefDTO detail(String anggotaId);
}
