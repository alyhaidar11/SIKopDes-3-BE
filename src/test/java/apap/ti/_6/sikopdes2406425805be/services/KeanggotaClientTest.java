package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaRefDTO;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class KeanggotaClientTest {

    @Test
    void defaultSearchOverloadDelegatesToSearchWithoutActiveFilter() {
        List<AnggotaRefDTO> expected = List.of(
                new AnggotaRefDTO("ANG-1", "N-1", "Ani", "AKTIF"));
        AtomicReference<String> delegatedSearch = new AtomicReference<>();
        KeanggotaClient client = new KeanggotaClient() {
            @Override
            public List<AnggotaRefDTO> cari(String search) {
                delegatedSearch.set(search);
                return expected;
            }

            @Override
            public Map<String, AnggotaRefDTO> batch(Collection<String> ids) {
                throw new UnsupportedOperationException();
            }

            @Override
            public AnggotaRefDTO detail(String anggotaId) {
                throw new UnsupportedOperationException();
            }
        };

        List<AnggotaRefDTO> result = client.cari(" Ani ", true);

        assertSame(expected, result);
        assertEquals(" Ani ", delegatedSearch.get());
    }
}
