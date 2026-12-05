# Angello — Thymeleaf modules
Scope: Angello's work in `Reparticion del trabajo.docx`; live view names and bindings are documented in `CONTRATO_VISTAS.md`.
Baseline: ac81715, `./mvnw test` passed 9 tests. Login, salón and project-wide accessibility integration belong to Yahir.

## Specs

- S1: “CUS-06: Monitor de Cocina (VistaCocina: ver comandas entrantes y cambiar estado a En Preparación / Listo para Servir).” Implement `cocina/vistaCocina.html` with the documented model/actions and alerts.
- S2: “CUS-07, 08, 09: Módulo de Caja (VistaCaja: cálculo automático de subtotal + 18% IGV, pago en Efectivo con vuelto, POS y Yape/Plin, y generación de comprobante).” Implement `caja/vistaCaja.html` and `caja/comprobante.html` with the documented model/actions, printable detail, and payment confirmation including change.
- S3: “CUS-10: Mantenimiento de Carta (VistaCarta: CRUD de platos, precios y estado disponible/activo).” Implement `carta/vistaCarta.html` using the existing actions, including documented category management and logical deactivation rather than deletion.
- S4: “Pruebas técnicas: 2 o 3 pruebas unitarias/integración en JUnit 5 para documentar en 3.9.3.” Add one public HTTP integration test per module; existing tests remain intact. Deliver evidence for the report; do not edit the group Word document.

## Tasks

- T1 | S1, S4 | Cocina view + public integration test | verified in `cda1b02`
- T2 | S2, S4 | Caja and receipt views + public integration test | verified in `cda1b02`
- T3 | S3, S4 | Carta view + public integration test | verified in `cda1b02`

## Log

- L1: Vale puedes seguiar avanzando e implementar todo
- L2: Initial writer preparation did not resolve the nested repository. Repository-bound workers later wrote the Caja and Carta views; Cocina, shared layout and integration checks were handled by the parent.
- L3: RED: all three new HTTP tests failed with `TemplateInputException` (missing views; exit 1). The first Cocina follow-ups caught a wrong timestamp property and a test fixture inconsistent with Salón's default state. Corrected both.
- L4: GREEN: `./mvnw test` passed all 12 tests (exit 0; 0 failures, errors or skips). The three `VistasAngelloTests` scenarios verify Cocina state transitions, Caja cash payment/receipt with S/ 29.20 change, and Carta price/availability changes. Executed with H2 and MockMvc, not PostgreSQL or a browser. `node --check` passed for the print button script.
- L5: Work-unit boundary `cda1b02` (489 additions): four templates, shared assets, three HTTP tests and ODD tracking; no backend or dependency changes. Native assessment: medium, `reviewDue: false`.
