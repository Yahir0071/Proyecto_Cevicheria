document.getElementById('imprimir')?.addEventListener('click', () => window.print());

const payment = document.getElementById('registro-pago');
if (payment) {
  const { montoRecibido, referenciaOperacion, nombreEmisor, metodoPago, tipoComprobante,
    tipoDocumentoCliente, numeroDocumentoCliente, nombreRazonSocialCliente } = payment.elements;

  function contingent(field, applies) {
    field.closest('.field').hidden = !applies;
    field.disabled = !applies;
    field.required = applies;
  }

  function update() {
    const cash = metodoPago.value === 'EFECTIVO';
    const wallet = metodoPago.value === 'YAPE_PLIN';
    const invoice = tipoComprobante.value === 'FACTURA';
    contingent(montoRecibido, cash);
    contingent(referenciaOperacion, !cash);
    contingent(nombreEmisor, wallet);
    nombreEmisor.minLength = 2;
    referenciaOperacion.maxLength = wallet ? 20 : 30;
    referenciaOperacion.pattern = wallet
      ? '(?:[A-Za-z0-9]|\\x2d){6,20}'
      : '(?:[A-Za-z0-9]|\\x2d|\\x2f){4,30}';
    referenciaOperacion.title = wallet
      ? 'Entre 6 y 20 caracteres: letras, números o guion.'
      : 'Entre 4 y 30 caracteres: letras, números, guion o barra.';
    for (const field of [tipoDocumentoCliente, numeroDocumentoCliente, nombreRazonSocialCliente]) {
      field.required = invoice;
    }
    tipoDocumentoCliente.setCustomValidity(invoice && tipoDocumentoCliente.value !== 'RUC'
      ? 'Selecciona RUC para emitir una factura.' : '');
    if (invoice) {
      numeroDocumentoCliente.pattern = '[0-9]{11}';
      numeroDocumentoCliente.title = 'Ingresa los 11 dígitos del RUC.';
    } else {
      numeroDocumentoCliente.removeAttribute('pattern');
      numeroDocumentoCliente.removeAttribute('title');
    }
  }

  payment.addEventListener('change', update);
  update();
}
