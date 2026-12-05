package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.Cevicheria_GP.model.entity.Cuenta;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoCuenta;

import java.util.List;
import java.util.Optional;

public interface CuentaRepository extends JpaRepository<Cuenta, Long> {
    Optional<Cuenta> findFirstByMesaIdMesaAndEstadoOrderByFechaHoraAperturaDesc(Long idMesa, EstadoCuenta estado);
    List<Cuenta> findByEstadoOrderByFechaHoraAperturaAsc(EstadoCuenta estado);

    @Query("""
            SELECT c FROM Cuenta c
            JOIN FETCH c.mesa
            WHERE c.estado = :estado
            ORDER BY c.fechaHoraApertura ASC
            """)
    List<Cuenta> findByEstadoConMesaOrderByFechaHoraAperturaAsc(@Param("estado") EstadoCuenta estado);
}
