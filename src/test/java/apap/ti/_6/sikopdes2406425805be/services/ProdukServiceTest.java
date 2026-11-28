package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.dto.produk.ProdukCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.produk.ProdukUpdateRequestDTO;
import apap.ti._6.sikopdes2406425805be.models.Produk;
import apap.ti._6.sikopdes2406425805be.repositories.ProdukRepository;
import apap.ti._6.sikopdes2406425805be.repositories.StokGeraiRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProdukServiceTest {

    @Mock
    private ProdukRepository produkRepository;
    @Mock
    private StokGeraiRepository stokGeraiRepository;
    @InjectMocks
    private ProdukService service;

    @Test
    void getAllRejectsUnknownStatus() {
        assertThrows(BadRequestException.class, () -> service.getAll(null, "tersedia"));
        verifyNoInteractions(produkRepository);
    }

    @Test
    void getAllEvaluatesSearchAndStatusSpecification() {
        Produk produk = produk("BRG0001", "BERAS", "Beras", 100L, 80L, true);
        when(produkRepository.findAll(any(Specification.class), any(Sort.class))).thenAnswer(invocation -> {
            Specification<Produk> specification = invocation.getArgument(0);
            SpecificationTestSupport.evaluate(specification);
            return List.of(produk);
        });

        var result = service.getAll(" BERAS ", "AKTIF");

        assertEquals(1, result.size());
        assertEquals("BERAS", result.get(0).getKodeProduk());
    }

    @Test
    void createTrimsFieldsAndBuildsDetail() {
        when(produkRepository.existsByKodeProdukIgnoreCase("BERAS")).thenReturn(false);
        when(produkRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(produkRepository.save(any(Produk.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(stokGeraiRepository.findByProduk_IdOrderByGerai_NamaAsc("BRG0001")).thenReturn(List.of());

        var result = service.create(new ProdukCreateRequestDTO(" BERAS ", " Beras ", 100L, 80L));

        assertEquals("BRG0001", result.getId());
        assertEquals("BERAS", result.getKodeProduk());
        assertEquals("Beras", result.getNama());
        assertEquals(100L, result.getHargaNormal());
    }

    @Test
    void rejectsInvalidPriceBeforeGeneratingId() {
        when(produkRepository.existsByKodeProdukIgnoreCase("BERAS")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> service.create(
                new ProdukCreateRequestDTO("BERAS", "Beras", 100L, 101L)));
    }

    @Test
    void getsProductDetailScopedToStore() {
        Produk produk = produk("BRG0001", "BERAS", "Beras", 100L, 80L, true);
        when(produkRepository.findById("BRG0001")).thenReturn(Optional.of(produk));
        when(stokGeraiRepository.findByProduk_IdAndGerai_IdOrderByGerai_NamaAsc("BRG0001", "GRI0001"))
                .thenReturn(List.of());

        var result = service.getDetail("BRG0001", "GRI0001");

        assertEquals("BRG0001", result.getId());
        assertEquals(List.of(), result.getDaftarStok());
    }

    @Test
    void listsAndLoadsInternalProducts() {
        Produk produk = produk("BRG0001", "BERAS", "Beras", 100L, 80L, true);
        when(produkRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))).thenReturn(List.of(produk));
        when(produkRepository.findByStatusAktif(false, Sort.by(Sort.Direction.ASC, "id")))
                .thenReturn(List.of());
        when(produkRepository.findById("BRG0001")).thenReturn(Optional.of(produk));

        assertEquals(1, service.getAllInternal(null).size());
        assertEquals(List.of(), service.getAllInternal(false));
        assertEquals("BRG0001", service.getDetailInternal("BRG0001").id());
    }

    @Test
    void batchInternalTrimsDeduplicatesAndSortsIds() {
        Produk first = produk("BRG0001", "BERAS", "Beras", 100L, 80L, true);
        Produk second = produk("BRG0002", "GULA", "Gula", 200L, 150L, true);
        when(produkRepository.findAllById(List.of("BRG0002", "BRG0001"))).thenReturn(List.of(second, first));

        var result = service.getBatchInternal(List.of(" BRG0002 ", "BRG0001", "BRG0002"));

        assertEquals(List.of("BRG0001", "BRG0002"), result.stream().map(r -> r.id()).toList());
    }

    @Test
    void updateChangesActiveProductAndBuildsUnscopedStockList() {
        Produk produk = produk("BRG0001", "BERAS", "Beras lama", 100L, 80L, true);
        when(produkRepository.findById("BRG0001")).thenReturn(Optional.of(produk));
        when(produkRepository.save(produk)).thenReturn(produk);
        when(stokGeraiRepository.findByProduk_IdOrderByGerai_NamaAsc("BRG0001")).thenReturn(List.of());

        var result = service.update("BRG0001", new ProdukUpdateRequestDTO(" Beras ", 120L, 90L));

        assertEquals("Beras", result.getNama());
        assertEquals(120L, result.getHargaNormal());
    }

    @Test
    void deactivatesAnActiveProductAndRejectsAnInactiveOne() {
        Produk produk = produk("BRG0001", "BERAS", "Beras", 100L, 80L, true);
        when(produkRepository.findById("BRG0001")).thenReturn(Optional.of(produk));
        when(produkRepository.save(produk)).thenReturn(produk);

        assertEquals(false, service.nonaktifkan("BRG0001").isStatusAktif());
        assertThrows(apap.ti._6.sikopdes2406425805be.exceptions.InactiveResourceException.class,
                () -> service.nonaktifkan("BRG0001"));
    }

    private Produk produk(String id, String code, String name, long normal, long member, boolean active) {
        Produk produk = new Produk();
        produk.setId(id);
        produk.setKodeProduk(code);
        produk.setNama(name);
        produk.setHargaNormal(normal);
        produk.setHargaAnggota(member);
        produk.setStatusAktif(active);
        return produk;
    }
}
