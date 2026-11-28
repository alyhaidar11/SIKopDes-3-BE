package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.models.PengaturanRetur;
import apap.ti._6.sikopdes2406425805be.repositories.PengaturanReturRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PengaturanReturServiceTest {

    @Mock
    private PengaturanReturRepository repository;
    @InjectMocks
    private PengaturanReturService service;

    @Test
    void createsDefaultSettingsWhenSingletonDoesNotExist() {
        when(repository.findById(PengaturanRetur.SINGLETON_ID)).thenReturn(Optional.empty());
        when(repository.save(any(PengaturanRetur.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PengaturanRetur actual = service.getPengaturanEntity();

        assertEquals(7, actual.getBatasHariRetur());
        assertEquals(500_000L, actual.getBatasPersetujuan());
        assertEquals("SISTEM", actual.getDiubahOleh());
        verify(repository).save(any(PengaturanRetur.class));
    }

    @Test
    void returnsExistingSettingsWithoutCreatingAnotherRow() {
        PengaturanRetur existing = new PengaturanRetur();
        existing.setDiubahOleh("ADMIN");
        when(repository.findById(PengaturanRetur.SINGLETON_ID)).thenReturn(Optional.of(existing));

        var response = service.getPengaturan();

        assertEquals(7, response.getBatasHariRetur());
        assertEquals("ADMIN", response.getDiubahOleh());
        verify(repository, org.mockito.Mockito.never()).save(any(PengaturanRetur.class));
    }

    @Test
    void updatesAndFlushesTheSingletonSettings() {
        PengaturanRetur existing = new PengaturanRetur();
        when(repository.findById(PengaturanRetur.SINGLETON_ID)).thenReturn(Optional.of(existing));
        when(repository.saveAndFlush(any(PengaturanRetur.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.updatePengaturan(
                new apap.ti._6.sikopdes2406425805be.dto.retur.PengaturanReturUpdateRequestDTO(14, 750_000L),
                "ADMIN");

        assertEquals(14, response.getBatasHariRetur());
        assertEquals(750_000L, response.getBatasPersetujuan());
        assertEquals("ADMIN", response.getDiubahOleh());
        verify(repository).saveAndFlush(existing);
    }
}
