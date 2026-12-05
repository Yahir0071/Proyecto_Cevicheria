# Contrato de Vistas Thymeleaf (Backend → Frontend)

**Proyecto:** Sistema de Gestión — Cevichería El Velero Viejo  
**Backend (Yahir):** Spring Boot 4 + Spring Data JPA + PostgreSQL (`velero_viejo_db`, esquema `cevicheria`)  
**Frontend (Angello):** Plantillas HTML en `src/main/resources/templates/` + CSS/JS en `src/main/resources/static/`

---

## 1. Credenciales de Prueba (Seed SQL)

Ejecutar primero `src/main/resources/db/01_schema_cevicheria.sql` y `02_seed_data.sql` en PostgreSQL (`velero_viejo_db`):

| Usuario (`nombreUsuario`) | Contraseña (`clave`) | Rol | Ruta inicial |
| :--- | :--- | :--- | :--- |
| `mesero` | `1234` | `MESERO` | `/salon` |
| `cocinero` | `1234` | `COCINERO` | `/cocina` |
| `cajero` | `1234` | `CAJERO` | `/caja` |
| `admin` | `1234` | `ADMINISTRADOR` | `/admin/carta` (tiene acceso a todos los módulos) |

---

## 2. Variables Globales (Sesión y Alertas)

Disponibles en todas las vistas después de iniciar sesión:

- **Sesión:**
  - `${session.usuarioId}`
  - `${session.usuarioNombre}` (ej. `"Carlos Mendoza Quispe"`)
  - `${session.usuarioRol}` (`MESERO`, `COCINERO`, `CAJERO`, `ADMINISTRADOR`)
- **Alertas Flash (en todas las vistas):**
  - `${mensajeExito}` → mostrar alerta verde si no es nulo.
  - `${mensajeError}` → mostrar alerta roja si no es nulo.
- **Accesibilidad RSU (obligatorio en todas las vistas / layout común):**
  - Barra superior con botones **Alto Contraste** (toggle clase CSS en `<body>`, guardado en `localStorage`) y **A+ / A-** (ajustar `font-size` raíz, guardado en `localStorage`).
- **Cerrar sesión:**
  - Formulario `POST /auth/logout` en el navbar.

---

## 3. Contrato por Módulo y Plantilla HTML

### Módulo 1 — Acceso (`CUS-01`)
- **Plantilla:** `src/main/resources/templates/acceso/vistaAcceso.html`
- **GET** `/auth/login` → muestra el login.
- **POST** `/auth/login` → campos del formulario:
  - `nombreUsuario` (text)
  - `clave` (password)
- **POST** `/auth/logout` → cierra sesión y redirige a `/auth/login`.

---

### Módulo 2 — Salón y Pedidos (`CUS-02`, `CUS-03`, `CUS-04`, `CUS-05`, `CUS-11`)
- **Plantilla:** `src/main/resources/templates/salon/vistaSalon.html`
- **GET** `/salon` o `/salon?idMesa={idMesa}`
  - **Atributos en `Model`:**
    - `${mesas}` → `List<Mesa>` (`idMesa`, `numero`, `capacidad`, `estado`: `DISPONIBLE` / `OCUPADA`)
    - `${categorias}` → `List<Categoria>` (`idCategoria`, `nombre`)
    - `${platos}` → `List<Plato>` (`idPlato`, `categoria.idCategoria`, `nombre`, `descripcion`, `precioActual`, `disponible`)
    - `${idMesaSeleccionada}` → `Long` (opcional)
    - `${pedidosActivos}` → `List<Pedido>` (si hay mesa seleccionada; cada pedido tiene `idPedido`, `numeroPedido`, `estado`, `detalles`)
- **POST** `/salon/mesa/{idMesa}/abrir` → ocupa la mesa y abre cuenta.
- **POST** `/pedidos/registrar` → registra la comanda (`RegistrarPedidoRequest`):
  - `idMesa` (hidden/select)
  - `items[0].idPlato`, `items[0].cantidad`, `items[0].indicaciones`
  - `items[1].idPlato`, `items[1].cantidad`, `items[1].indicaciones` ...
  - *(Si algún plato tiene `disponible == false`, el backend bloquea el registro y devuelve `mensajeError` — Excepción `E1` de `CUS-04`).*
- **POST** `/pedidos/{idPedido}/anular` → anulación total (`CUS-11`):
  - `motivo` (obligatorio)
  - `idMesa` (opcional, para regresar a la misma mesa)
  - *(Si el pedido ya está `LISTO_PARA_SERVIR`, el backend lo bloquea y devuelve `mensajeError` — Excepción `E1`).*
- **POST** `/pedidos/detalle/{idDetalle}/anular` → anulación parcial:
  - `cantidad` (int > 0)
  - `motivo` (obligatorio)
  - `idMesa` (opcional)

---

### Módulo 3 — Monitor de Cocina (`CUS-06`)
- **Plantilla:** `src/main/resources/templates/cocina/vistaCocina.html`
- **GET** `/cocina`
  - **Atributos en `Model`:**
    - `${comandas}` → `List<Pedido>` en estado `PENDIENTE` o `EN_PREPARACION` (ordenadas por hora). Cada pedido tiene `idPedido`, `numeroPedido`, `mesa.numero`, `fechaHoraRegistro`, `estado`, `detalles` (`plato.nombre`, `cantidad`, `indicaciones`, `estadoPreparacion`).
    - `${anulaciones}` → `List<Anulacion>` recientes (para mostrar alerta visual de pedidos/ítems anulados).
- **POST** `/cocina/comandas/{idPedido}/iniciar` → cambia de `PENDIENTE` a `EN_PREPARACION`.
- **POST** `/cocina/comandas/{idPedido}/listo` → cambia a `LISTO_PARA_SERVIR`.
- **POST** `/cocina/comandas/{idPedido}/por-cobrar` → cambia de `LISTO_PARA_SERVIR` a `POR_COBRAR`.
- *(Tip: agregar `<meta http-equiv="refresh" content="10">` o `setInterval(() => location.reload(), 10000)` en `vistaCocina.html` para refresco automático).*

---

### Módulo 4 — Caja, Cobros y Comprobantes (`CUS-07`, `CUS-08`, `CUS-09`)
- **Plantilla principal:** `src/main/resources/templates/caja/vistaCaja.html`
- **Plantilla comprobante imprimible:** `src/main/resources/templates/caja/comprobante.html`
- **GET** `/caja` o `/caja?idCuenta={idCuenta}`
  - **Atributos en `Model`:**
    - `${cuentasAbiertas}` → `List<Cuenta>` (`idCuenta`, `mesa.numero`, `fechaHoraApertura`)
    - `${metodosPago}` → `[EFECTIVO, TARJETA_POS, YAPE_PLIN]`
    - `${tiposComprobante}` → `[BOLETA, FACTURA]`
    - `${tiposDocumento}` → `[DNI, RUC, CE]`
    - `${resumenCuenta}` → `ResumenCuentaDTO` (cuando se selecciona una cuenta):
      - `idCuenta`, `numeroMesa`, `subtotal`, `igv`, `total`, `tasaIgv`
      - `lineas` → `List<LineaResumenDTO>` (`nombrePlato`, `cantidadVigente`, `precioUnitario`, `importe`)
- **POST** `/pagos/procesar` → procesa cobro y emite comprobante (`ProcesarPagoRequest`):
  - `idCuenta` (obligatorio)
  - `metodoPago` (`EFECTIVO`, `TARJETA_POS`, `YAPE_PLIN`)
  - `montoRecibido` (obligatorio si `EFECTIVO`)
  - `referenciaOperacion` (obligatorio si `TARJETA_POS` o `YAPE_PLIN`)
  - `nombreEmisor` (obligatorio si `YAPE_PLIN`)
  - `tipoComprobante` (`BOLETA` o `FACTURA`)
  - `tipoDocumentoCliente`, `numeroDocumentoCliente`, `nombreRazonSocialCliente`, `direccionCliente`, `correoCliente` (obligatorio RUC de 11 dígitos + Razón Social si es `FACTURA`).
- **GET** `/pagos/comprobante/{idComprobante}` → renderiza `caja/comprobante.html`:
  - `${comprobante}` (`tipo`, `numeroCompleto`, `fechaHoraEmision`, `subtotal`, `igv`, `total`, `cliente`)
  - `${resumenCuenta}` (detalle de platos consumidos; ideal para botón `window.print()`).

---

### Módulo 5 — Mantenimiento de Carta (`CUS-10`)
- **Plantilla:** `src/main/resources/templates/carta/vistaCarta.html`
- **GET** `/admin/carta`
  - **Atributos en `Model`:**
    - `${categorias}` → `List<Categoria>`
    - `${platos}` → `List<Plato>`
- **POST** `/admin/carta/platos/guardar` → crear o editar plato:
  - `idPlato` (opcional: vacío para crear, con ID para editar)
  - `idCategoria`, `nombre`, `descripcion`, `precioActual`, `imagenUrl`, `disponible`, `activo`
- **POST** `/admin/carta/platos/{idPlato}/disponibilidad` → parámetro `disponible` (`true`/`false`).
- **POST** `/admin/carta/platos/{idPlato}/activo` → parámetro `activo` (`true`/`false`).

---

## 4. Cómo ejecutar el proyecto

- **Con PostgreSQL local** (`velero_viejo_db`, clave `1234`):
  ```bash
  ./mvnw spring-boot:run
  ```
- **Con Supabase (perfil `supabase`):**
  Configurar `SUPABASE_DB_URL`, `SUPABASE_DB_USER`, `SUPABASE_DB_PASSWORD` y ejecutar:
  ```bash
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=supabase
  ```
- **Ejecutar pruebas JUnit 5 (usa H2 en memoria, no requiere PostgreSQL):**
  ```bash
  ./mvnw test
  ```
