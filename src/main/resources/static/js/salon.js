(() => {
  const tabs = document.querySelectorAll('.cat-tab');
  const cards = document.querySelectorAll('.plato-item');

  tabs.forEach((tab) => {
    tab.addEventListener('click', () => {
      tabs.forEach((t) => t.classList.remove('active'));
      tab.classList.add('active');
      const selected = tab.dataset.categoria;
      cards.forEach((card) => {
        card.hidden = selected !== 'todas' && card.dataset.categoria !== selected;
      });
    });
  });

  const qtyInputs = document.querySelectorAll('.qty-input');
  const resumenCantidad = document.getElementById('resumen-cantidad');
  const resumenParcial = document.getElementById('resumen-parcial');

  function actualizarResumen() {
    let totalItems = 0;
    let totalMonto = 0;
    qtyInputs.forEach((input) => {
      const qty = Math.max(0, parseInt(input.value, 10) || 0);
      const card = input.closest('.plato-item');
      const precio = parseFloat(card?.dataset.precio || '0') || 0;
      totalItems += qty;
      totalMonto += qty * precio;
    });
    if (resumenCantidad) resumenCantidad.textContent = String(totalItems);
    if (resumenParcial) resumenParcial.textContent = totalMonto.toFixed(2);
  }

  qtyInputs.forEach((input) => {
    input.addEventListener('input', actualizarResumen);
    input.addEventListener('change', actualizarResumen);
  });

  document.getElementById('btn-limpiar-comanda')?.addEventListener('click', () => {
    setTimeout(actualizarResumen, 0);
  });

  actualizarResumen();
})();
