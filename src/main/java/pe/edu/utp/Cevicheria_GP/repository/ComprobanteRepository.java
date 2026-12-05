package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.Cevicheria_GP.model.entity.Comprobante;
import pe.edu.utp.Cevicheria_GP.model.enums.TipoComprobante;

import java.util.Optional;

public interface ComprobanteRepository extends JpaRepository<Comprobante, Long> {
    Optional<Comprobante> findByCuentaIdCuenta(Long idCuenta);

    @Query("SELECT COALESCE(MAX(c.correlativo), 0) FROM Comprobante c WHERE c.tipo = :tipo AND c.serie = :serie")
    Integer obtenerUltimoCorrelativo(@Param("tipo") TipoComprobante tipo, @Param("serie") String serie);
}
