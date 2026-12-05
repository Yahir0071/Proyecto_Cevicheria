package pe.edu.utp.Cevicheria_GP.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.Cevicheria_GP.model.entity.Cliente;
import pe.edu.utp.Cevicheria_GP.model.enums.TipoDocumento;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByTipoDocumentoAndNumeroDocumento(TipoDocumento tipoDocumento, String numeroDocumento);
}
