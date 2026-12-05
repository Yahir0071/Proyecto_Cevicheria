# Sistema de Gestión — Cevichería El Velero Viejo

Prototipo web desarrollado en **Java 21 + Spring Boot + Thymeleaf + Spring Data JPA + PostgreSQL** para la gestión integral de atención en salón, comandas de cocina, caja/cobros, comprobantes y mantenimiento de carta de la **Cevichería El Velero Viejo** (Santa Clara, Ate, Lima).

Proyecto académico del curso **Análisis y Diseño de Sistemas de Información** (UTP, 2026-II).

---

## Arquitectura y Stack Tecnológico

- **Lenguaje y Framework:** Java 21, Spring Boot 4.2 (Spring MVC + Spring Data JPA + Thymeleaf + Validation + BCrypt).
- **Base de Datos:** PostgreSQL (`velero_viejo_db`, esquema `cevicheria`, 12 tablas normalizadas) + perfil listo para **Supabase**.
- **Pruebas:** JUnit 5 + H2 en memoria (modo PostgreSQL).
- **Patrones aplicados:** Arquitectura en Capas (N-Tier), MVC y DAO mediante `JpaRepository`.

```text
src/main/java/pe/edu/utp/Cevicheria_GP/
├── config/       # Sesiones y RolInterceptor por módulo
├── controller/   # AccesoController, PedidoController, CocinaController, PagoController, CartaController
├── dto/          # DTOs de entrada/salida (pedidos, resumen de cuenta, pagos)
├── exception/    # ReglaNegocioException
├── model/
│   ├── entity/   # 12 entidades JPA mapeadas al esquema cevicheria
│   └── enums/    # 8 enums de dominio
├── repository/   # 12 interfaces JpaRepository (DAO)
└── service/      # AccesoService, IPedidoService/PedidoService, CocinaService, PagoService, CartaService
```

---

## Casos de Uso Cubiertos en el Backend

- **CUS-01:** Autenticación de usuarios con BCrypt y control de acceso por rol (`MESERO`, `COCINERO`, `CAJERO`, `ADMINISTRADOR`).
- **CUS-02:** Consulta y apertura de mesas del salón.
- **CUS-03, CUS-04, CUS-05:** Registro transaccional de comandas con validación de disponibilidad de platos (`E1`), correlativo automático y envío a cocina.
- **CUS-06:** Monitor de cocina (cola de comandas, alertas de anulación y cambio de estados).
- **CUS-07, CUS-08, CUS-09:** Preliquidación automática (subtotal + 18% IGV), cobro en Efectivo (con cálculo de vuelto y validación de monto insuficiente), Tarjeta POS o Yape/Plin, cierre de mesa y emisión de Boleta (`B001`) / Factura (`F001`).
- **CUS-10:** Mantenimiento de carta de platos (CRUD, precios, disponibilidad y estado activo).
- **CUS-11:** Anulación total o parcial de comandas con motivo obligatorio y bloqueo si cocina ya marcó el pedido como listo (`E1`).

---

## Configuración Rápida

### 1. Base de Datos Local (PostgreSQL)
1. Crear la base de datos `velero_viejo_db` en PostgreSQL.
2. Ejecutar en orden los scripts ubicados en `src/main/resources/db/`:
   - `01_schema_cevicheria.sql` (crea el esquema `cevicheria` y las 12 tablas).
   - `02_seed_data.sql` (inserta roles, 4 usuarios de prueba, 8 mesas, 4 categorías y 14 platos).
3. Verificar usuario/clave en `src/main/resources/application.properties` (por defecto `postgres` / `1234`, configurable con variables de entorno `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`).

### 2. Conexión a Supabase (opcional)
Ejecutar los mismos scripts SQL en el SQL Editor de Supabase y arrancar con el perfil `supabase`:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=supabase
```
Definiendo las variables `SUPABASE_DB_URL`, `SUPABASE_DB_USER` y `SUPABASE_DB_PASSWORD`.

### 3. Ejecutar la aplicación y pruebas
```bash
# Ejecutar pruebas unitarias y de integración (usa H2 en memoria)
./mvnw test

# Iniciar servidor en http://localhost:8080
./mvnw spring-boot:run
```

---

## Usuarios de Prueba

| Usuario | Contraseña | Rol | Módulo inicial |
| :--- | :--- | :--- | :--- |
| `mesero` | `1234` | `MESERO` | `/salon` |
| `cocinero` | `1234` | `COCINERO` | `/cocina` |
| `cajero` | `1234` | `CAJERO` | `/caja` |
| `admin` | `1234` | `ADMINISTRADOR` | `/admin/carta` |

---

## Guía para Frontend (Thymeleaf)

Consultar [`CONTRATO_VISTAS.md`](./CONTRATO_VISTAS.md) para ver el detalle de rutas HTTP, plantillas esperadas en `src/main/resources/templates/`, atributos del modelo `${...}` y campos de formularios.
