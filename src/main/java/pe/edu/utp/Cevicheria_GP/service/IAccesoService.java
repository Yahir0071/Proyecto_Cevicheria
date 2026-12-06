package pe.edu.utp.Cevicheria_GP.service;

import pe.edu.utp.Cevicheria_GP.model.entity.Usuario;

/**
 * Interfaz del servicio de Acceso y Autenticación (CUS-01).
 */
public interface IAccesoService {

    Usuario autenticar(String nombreUsuario, String clavePlana);

    String codificarClave(String clavePlana);

    String rutaInicioPorRol(String nombreRol);
}
