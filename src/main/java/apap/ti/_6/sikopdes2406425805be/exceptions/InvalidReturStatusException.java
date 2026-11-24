package apap.ti._6.sikopdes2406425805be.exceptions;

import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import org.springframework.http.HttpStatus;

public class InvalidReturStatusException extends AppException {

    public InvalidReturStatusException(String returId, StatusRetur status) {
        super("Retur " + returId + " berstatus " + status
                + " sehingga tidak dapat diproses. "
                + "Hanya retur berstatus MENUNGGU_PERSETUJUAN yang dapat ditolak",
                HttpStatus.CONFLICT);
    }
}