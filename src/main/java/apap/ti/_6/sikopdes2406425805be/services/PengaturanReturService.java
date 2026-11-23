package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.retur.PengaturanReturResponseDTO;
import apap.ti._6.sikopdes2406425805be.models.PengaturanRetur;
import apap.ti._6.sikopdes2406425805be.repositories.PengaturanReturRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}