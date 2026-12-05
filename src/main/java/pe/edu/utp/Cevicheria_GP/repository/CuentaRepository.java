package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.Cevicheria_GP.model.entity.Cuenta;
import pe.edu.utp.Cevicheria_GP.model.enums.EstadoCuenta;

import java.util.List;
import java.util.Optional;

public interface CuentaRepository extends JpaRepository<Cuenta, Long> {
    Optional<Cuenta> findFirstByMesaIdMesaAndEstadoOrderByFechaHoraAperturaDesc(Long idMesa, EstadoCuenta estado);
    List<Cuenta> findByEstadoOrderByFechaHoraAperturaAsc(EstadoCuenta estado);
}
