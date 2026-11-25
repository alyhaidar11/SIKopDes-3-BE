package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class AnggotaService {

    private final KeanggotaClient keanggotaClient;

    public AnggotaService(KeanggotaClient keanggotaClient) {
        this.keanggotaClient = keanggotaClient;
    }

    // Read-only: data berasal dari KD1, tidak disimpan di KD3.
    public List<AnggotaResponseDTO> getAll(String search, String aktif) {
        Boolean aktifFilter = parseAktif(aktif);

        return keanggotaClient.daftar(search, aktifFilter).stream()
                .sorted(Comparator.comparing(
                        AnggotaResponseDTO::nama,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    private Boolean parseAktif(String aktif) {
        if (aktif == null || aktif.isBlank()) {
            return null;
        }
        return switch (aktif.trim().toLowerCase(Locale.ROOT)) {
            case "true" -> Boolean.TRUE;
            case "false" -> Boolean.FALSE;
            default -> throw new BadRequestException(
                    "Parameter aktif tidak valid: " + aktif + ". Gunakan true atau false");
        };
    }
}