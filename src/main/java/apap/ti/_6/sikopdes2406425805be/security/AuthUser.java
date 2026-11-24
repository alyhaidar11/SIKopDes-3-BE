package apap.ti._6.sikopdes2406425805be.security;

import apap.ti._6.sikopdes2406425805be.exceptions.ForbiddenException;

public record AuthUser(
        String id,
        String username,
        String nama,
        Role role,
        String anggotaId,
        String geraiId,
        String gudangId) {

    public static final String REQUEST_ATTRIBUTE = "authUser";

    public void requireGerai(String idGerai) {
        if (role != Role.KASIR) {
            return;
        }
        if (isBlank(geraiId) || idGerai == null || !idGerai.trim().equals(geraiId)) {
            throw new ForbiddenException();
        }
    }

    public String scopeGerai(String idGerai) {
        if (role != Role.KASIR) {
            return idGerai;
        }
        if (isBlank(geraiId)) {
            throw new ForbiddenException();
        }
        if (isBlank(idGerai)) {
            return geraiId;
        }
        requireGerai(idGerai);
        return idGerai.trim();
    }

    public void requireAnggota(String idAnggota) {
        if (role != Role.ANGGOTA) {
            return;
        }
        if (isBlank(anggotaId) || idAnggota == null || !idAnggota.trim().equals(anggotaId)) {
            throw new ForbiddenException();
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    public String scopeAnggota() {
        if (role != Role.ANGGOTA) {
            return null;
        }
        if (isBlank(anggotaId)) {
            throw new ForbiddenException();
        }
        return anggotaId;
    }
}