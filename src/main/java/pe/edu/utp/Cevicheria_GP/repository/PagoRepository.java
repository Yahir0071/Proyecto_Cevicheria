package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.Cevicheria_GP.model.entity.Pago;

import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {
    Optional<Pago> findByCuentaIdCuenta(Long idCuenta);
}
