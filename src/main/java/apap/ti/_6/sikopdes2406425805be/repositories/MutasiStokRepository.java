package apap.ti._6.sikopdes2406425805be.repositories;

import apap.ti._6.sikopdes2406425805be.models.MutasiStok;
import apap.ti._6.sikopdes2406425805be.models.MutasiStok.SumberMutasi;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MutasiStokRepository
        extends JpaRepository<MutasiStok, String>, JpaSpecificationExecutor<MutasiStok> {

    List<MutasiStok> findByGerai_Id(String geraiId);

    List<MutasiStok> findByProduk_Id(String produkId);

    List<MutasiStok> findByReferensiId(String referensiId);

    Optional<MutasiStok> findFirstByReferensiIdAndSumber(String referensiId, MutasiStok.SumberMutasi sumber);

    List<MutasiStok> findByGerai_IdAndProduk_Id(String geraiId, String produkId);

    Optional<MutasiStok> findTopByOrderByIdDesc();

    List<MutasiStok> findByReferensiIdAndSumber(String referensiId, SumberMutasi sumber);
    
    @Override
    @EntityGraph(attributePaths = {"gerai", "produk"})
    List<MutasiStok> findAll(Specification<MutasiStok> spec, Sort sort);
}