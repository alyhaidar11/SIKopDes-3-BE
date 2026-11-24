package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.retur.ReturPenolakanRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.exceptions.InvalidReturStatusException;
import apap.ti._6.sikopdes2406425805be.exceptions.ResourceNotFoundException;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReturService {

    private final ReturPenjualanRepository returPenjualanRepository;

    public ReturService(ReturPenjualanRepository returPenjualanRepository) {
        this.returPenjualanRepository = returPenjualanRepository;
    }

    @Transactional
    public ReturResponseDTO tolak(String id, ReturPenolakanRequestDTO request, AuthUser user) {
        ReturPenjualan retur = returPenjualanRepository.findWithLockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Retur", id));

        if (retur.getStatus() != StatusRetur.MENUNGGU_PERSETUJUAN) {
            throw new InvalidReturStatusException(retur.getId(), retur.getStatus());
        }

        String alasan = request.getAlasanPenolakan() == null ? "" : request.getAlasanPenolakan().trim();
        if (alasan.isEmpty()) {
            throw new BadRequestException("Alasan penolakan wajib diisi");
        }

        retur.setStatus(StatusRetur.DITOLAK);
        retur.setAlasanPenolakan(alasan);
        retur.setDiputuskanOleh(user.nama());
        retur.setTanggalKeputusan(LocalDateTime.now());

        return ReturResponseDTO.fromEntity(returPenjualanRepository.save(retur));
    }
}