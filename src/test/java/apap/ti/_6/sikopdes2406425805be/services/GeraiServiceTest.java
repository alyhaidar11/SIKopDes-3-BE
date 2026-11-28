package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.dto.gerai.GeraiCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.models.Gerai;
import apap.ti._6.sikopdes2406425805be.repositories.GeraiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.StokGeraiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class GeraiServiceTest {

    @Mock
    private GeraiRepository geraiRepository;
    @Mock
    private StokGeraiRepository stokGeraiRepository;
    @Mock
    private TransaksiPenjualanRepository transaksiPenjualanRepository;
    @InjectMocks
    private GeraiService service;

    @Test
    void getAllRejectsUnknownStatus() {
        assertThrows(BadRequestException.class, () -> service.getAll(null, "tersedia"));
        verifyNoInteractions(geraiRepository);
    }

    @Test
    void getBatchInternalReturnsEmptyForMissingIds() {
        assertEquals(List.of(), service.getBatchInternal(List.of()));
        verifyNoInteractions(geraiRepository);
    }

    @Test
    void getAllEvaluatesSearchAndStatusSpecification() {
        Gerai gerai = gerai("GRI0001", "TOKO-1", "Toko Satu", true);
        when(geraiRepository.findAll(any(Specification.class), any(Sort.class))).thenAnswer(invocation -> {
            Specification<Gerai> specification = invocation.getArgument(0);
            SpecificationTestSupport.evaluate(specification);
            return List.of(gerai);
        });

        var result = service.getAll(" TOKO ", "AKTIF");

        assertEquals(1, result.size());
        assertEquals("TOKO-1", result.get(0).getKodeGerai());
    }

    @Test
    void createNormalizesFieldsAndGeneratesFirstId() {
        when(geraiRepository.existsByKodeGeraiIgnoreCase("TOKO-1")).thenReturn(false);
        when(geraiRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(geraiRepository.save(any(Gerai.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(stokGeraiRepository.countByGerai_Id("GRI0001")).thenReturn(3L);
        when(stokGeraiRepository.countByGerai_IdAndJumlahGreaterThan("GRI0001", 0)).thenReturn(2L);
        when(transaksiPenjualanRepository.findTop5ByGerai_IdOrderByTanggalTransaksiDescIdDesc("GRI0001"))
                .thenReturn(List.of());

        var result = service.create(new GeraiCreateRequestDTO(
                " TOKO-1 ", " Toko Satu ", " Jalan Satu ", -6.2, 106.8));

        assertEquals("GRI0001", result.getId());
        assertEquals("TOKO-1", result.getKodeGerai());
        assertEquals("Toko Satu", result.getNama());
        assertEquals(3L, result.getJumlahRecordStok());
        assertEquals(2L, result.getJumlahProdukDenganStok());
    }

    @Test
    void rejectsInactiveGeraiFromUpdate() {
        when(geraiRepository.findById("GRI0001")).thenReturn(Optional.of(gerai(
                "GRI0001", "TOKO-1", "Toko Satu", false)));

        assertThrows(apap.ti._6.sikopdes2406425805be.exceptions.InactiveResourceException.class,
                () -> service.update("GRI0001",
                        new apap.ti._6.sikopdes2406425805be.dto.gerai.GeraiUpdateRequestDTO()));
    }

    @Test
    void listsAndLoadsInternalGeraiRecords() {
        Gerai gerai = gerai("GRI0001", "TOKO-1", "Toko Satu", true);
        when(geraiRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))).thenReturn(List.of(gerai));
        when(geraiRepository.findByStatusAktif(true, Sort.by(Sort.Direction.ASC, "id")))
                .thenReturn(List.of(gerai));
        when(geraiRepository.findById("GRI0001")).thenReturn(Optional.of(gerai));

        assertEquals(1, service.getAllInternal(null).size());
        assertEquals(1, service.getAllInternal(true).size());
        assertEquals("GRI0001", service.getDetailInternal("GRI0001").id());
        verify(geraiRepository).findByStatusAktif(true, Sort.by(Sort.Direction.ASC, "id"));
    }

    @Test
    void batchInternalTrimsDeduplicatesAndSortsIds() {
        Gerai first = gerai("GRI0001", "TOKO-1", "Toko Satu", true);
        Gerai second = gerai("GRI0002", "TOKO-2", "Toko Dua", true);
        when(geraiRepository.findAllById(List.of("GRI0002", "GRI0001"))).thenReturn(List.of(second, first));

        var result = service.getBatchInternal(
                Arrays.asList(" GRI0002 ", "GRI0001", "GRI0002", " ", null));

        assertEquals(List.of("GRI0001", "GRI0002"), result.stream().map(r -> r.id()).toList());
    }

    @Test
    void updateSavesTrimmedValuesAndBuildsDetail() {
        Gerai gerai = gerai("GRI0001", "TOKO-1", "Lama", true);
        when(geraiRepository.findById("GRI0001")).thenReturn(Optional.of(gerai));
        when(geraiRepository.save(gerai)).thenReturn(gerai);
        when(stokGeraiRepository.countByGerai_Id("GRI0001")).thenReturn(1L);
        when(stokGeraiRepository.countByGerai_IdAndJumlahGreaterThan("GRI0001", 0)).thenReturn(1L);
        when(transaksiPenjualanRepository.findTop5ByGerai_IdOrderByTanggalTransaksiDescIdDesc("GRI0001"))
                .thenReturn(List.of());

        var result = service.update("GRI0001",
                new apap.ti._6.sikopdes2406425805be.dto.gerai.GeraiUpdateRequestDTO(
                        " Baru ", " Alamat Baru ", -6.0, 106.0));

        assertEquals("Baru", result.getNama());
        assertEquals("Alamat Baru", gerai.getAlamat());
    }

    @Test
    void deactivatesAnActiveGeraiAndRejectsAnInactiveOne() {
        Gerai gerai = gerai("GRI0001", "TOKO-1", "Toko Satu", true);
        when(geraiRepository.findById("GRI0001")).thenReturn(Optional.of(gerai));
        when(geraiRepository.save(gerai)).thenReturn(gerai);

        assertEquals(false, service.nonaktifkan("GRI0001").isStatusAktif());
        assertThrows(apap.ti._6.sikopdes2406425805be.exceptions.InactiveResourceException.class,
                () -> service.nonaktifkan("GRI0001"));
    }

    @Test
    void rejectsInactiveGeraiWhenAnActiveOneIsRequired() {
        when(geraiRepository.findById("GRI0001")).thenReturn(Optional.of(
                gerai("GRI0001", "TOKO-1", "Toko Satu", false)));
        assertThrows(apap.ti._6.sikopdes2406425805be.exceptions.InactiveResourceException.class,
                () -> service.getGeraiAktifById("GRI0001"));
    }

    private Gerai gerai(String id, String code, String name, boolean active) {
        Gerai gerai = new Gerai();
        gerai.setId(id);
        gerai.setKodeGerai(code);
        gerai.setNama(name);
        gerai.setAlamat("Alamat");
        gerai.setLatitude(1.0);
        gerai.setLongitude(2.0);
        gerai.setStatusAktif(active);
        return gerai;
    }
}
