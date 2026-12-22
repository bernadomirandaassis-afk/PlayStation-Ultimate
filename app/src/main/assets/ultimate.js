'use strict';

document.addEventListener('DOMContentLoaded', () => {
  const picker = document.getElementById('gameFile');
  const chosen = document.getElementById('chosen');
  const libraryButton = document.getElementById('libraryBtn');
  const aboutButton = document.getElementById('aboutBtn');
  const catalog = document.getElementById('gameCatalog');
  const games = window.PlayStationUltimateGames || [];
  if (catalog) {
    catalog.replaceChildren();
    games.forEach((game) => {
      const tile = document.createElement('div');
      tile.className = 'tile';
      const disc = document.createElement('div');
      disc.className = 'disc';
      disc.setAttribute('aria-hidden', 'true');
      const info = document.createElement('div');
      info.className = 'info';
      const title = document.createElement('strong');
      title.textContent = game.title + ' (' + game.subtitle + ')';
      const detail = document.createElement('small');
      detail.textContent = game.platform + ' • ' + game.statusLabel + '. ' + game.note;
      info.append(title, detail);
      tile.append(disc, info);
      catalog.append(tile);
    });
  }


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
