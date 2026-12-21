'use strict';

document.addEventListener('DOMContentLoaded', () => {
  const picker = document.getElementById('gameFile');
  const chosen = document.getElementById('chosen');
  const libraryButton = document.getElementById('libraryBtn');
  const aboutButton = document.getElementById('aboutBtn');

  libraryButton.addEventListener('click', () => {
    if (window.AndroidBridge && typeof window.AndroidBridge.openNativeLibrary === 'function') {
      window.AndroidBridge.openNativeLibrary();
    } else {
      picker.click();
    }
  });

  picker.addEventListener('change', () => {
    const file = picker.files && picker.files[0];
    chosen.textContent = file
      ? 'Arquivo selecionado: ' + file.name + ' (' + Math.round(file.size / 1048576) +
        ' MB). Para executar, abra a biblioteca nativa do Play!.'
      : 'Nenhum arquivo selecionado.';
  });

  aboutButton.addEventListener('click', () => {
    window.alert('PlayStation Ultimate\nInterface PlayStation Ultimate conectada ao aplicativo Android do Play!. A compatibilidade dos jogos ainda precisa ser testada.');
  });
});
