package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.retur.PengaturanReturResponseDTO;
import apap.ti._6.sikopdes2406425805be.models.PengaturanRetur;
import apap.ti._6.sikopdes2406425805be.repositories.PengaturanReturRepository;

import java.time.LocalDateTime;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import apap.ti._6.sikopdes2406425805be.dto.retur.PengaturanReturUpdateRequestDTO;

@Service
public class PengaturanReturService {

    private final PengaturanReturRepository pengaturanReturRepository;

    public PengaturanReturService(PengaturanReturRepository pengaturanReturRepository) {
        this.pengaturanReturRepository = pengaturanReturRepository;
    }

    @Transactional
    public PengaturanReturResponseDTO getPengaturan() {
        return PengaturanReturResponseDTO.fromEntity(getPengaturanEntity());
    }

    @Transactional
    public PengaturanRetur getPengaturanEntity() {
        return pengaturanReturRepository.findById(PengaturanRetur.SINGLETON_ID)
                .orElseGet(() -> {
                    PengaturanRetur baru = new PengaturanRetur();
                    baru.setDiubahOleh("SISTEM");
                    return pengaturanReturRepository.save(baru);
                });
    }

    @Transactional
    public PengaturanReturResponseDTO updatePengaturan(
            PengaturanReturUpdateRequestDTO request, String diubahOleh) {

        PengaturanRetur pengaturan = getPengaturanEntity();

        pengaturan.setBatasHariRetur(request.getBatasHariRetur());
        pengaturan.setBatasPersetujuan(request.getBatasPersetujuan());
        pengaturan.setDiubahOleh(diubahOleh);
        pengaturan.setUpdatedAt(LocalDateTime.now());

        PengaturanRetur updatedPengaturan =
                pengaturanReturRepository.saveAndFlush(pengaturan);

        return PengaturanReturResponseDTO.fromEntity(updatedPengaturan);
    }
}