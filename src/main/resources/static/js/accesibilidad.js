(() => {
  const KEY_CONTRAST = 'velero_a11y_contrast';
  const KEY_SCALE = 'velero_a11y_scale';
  const MIN_SCALE = 85;
  const MAX_SCALE = 150;
  const STEP = 10;

  const root = document.documentElement;

  function getScale() {
    const saved = Number(localStorage.getItem(KEY_SCALE));
    return Number.isFinite(saved) && saved >= MIN_SCALE && saved <= MAX_SCALE ? saved : 100;
  }

  function applyState() {
    const highContrast = localStorage.getItem(KEY_CONTRAST) === '1';
    const scale = getScale();
    root.classList.toggle('high-contrast', highContrast);
    root.style.fontSize = `${scale}%`;

    const btnContrast = document.getElementById('a11y-contrast');
    if (btnContrast) {
      btnContrast.setAttribute('aria-pressed', String(highContrast));
      btnContrast.textContent = highContrast ? 'Contraste normal' : 'Alto contraste';
    }
    const labelScale = document.getElementById('a11y-scale-label');
    if (labelScale) {
      labelScale.textContent = `${scale}%`;
    }
  }

  applyState();

  document.addEventListener('DOMContentLoaded', () => {
    applyState();

    document.getElementById('a11y-contrast')?.addEventListener('click', () => {
      const next = localStorage.getItem(KEY_CONTRAST) !== '1';
      localStorage.setItem(KEY_CONTRAST, next ? '1' : '0');
      applyState();
    });

    document.getElementById('a11y-dec')?.addEventListener('click', () => {
      const next = Math.max(MIN_SCALE, getScale() - STEP);
      localStorage.setItem(KEY_SCALE, String(next));
      applyState();
    });

    document.getElementById('a11y-reset')?.addEventListener('click', () => {
      localStorage.setItem(KEY_SCALE, '100');
      applyState();
    });

    document.getElementById('a11y-inc')?.addEventListener('click', () => {
      const next = Math.min(MAX_SCALE, getScale() + STEP);
      localStorage.setItem(KEY_SCALE, String(next));
      applyState();
    });
  });
})();
