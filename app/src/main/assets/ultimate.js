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
      const tile = document.createElement('button');
      tile.type = 'button';
      tile.className = 'tile game-card';
      tile.setAttribute('aria-label', 'Selecionar ' + game.title);

      const stage = document.createElement('div');
      stage.className = 'game-stage';
      const cover = document.createElement('div');
      cover.className = 'game-cover';
      const coverTitle = document.createElement('strong');
      coverTitle.textContent = game.title;
      const coverYear = document.createElement('small');
      coverYear.textContent = 'PLAYSTATION 2 • ' + (game.year || 'CLÁSSICO');
      cover.append(coverTitle, coverYear);

      const disc = document.createElement('div');
      disc.className = 'game-disc';
      disc.setAttribute('aria-hidden', 'true');
      stage.append(cover, disc);

      const info = document.createElement('div');
      info.className = 'info';
      const title = document.createElement('strong');
      title.textContent = game.title + ' (' + game.subtitle + ')';
      const detail = document.createElement('small');
      detail.textContent = game.platform + ' • ' + game.statusLabel + '. ' + game.note;
      info.append(title, detail);
      tile.append(stage, info);

      tile.addEventListener('click', () => {
        if (tile.disabled) return;
        tile.disabled = true;
        stage.classList.add('is-opening');
        detail.textContent = 'A capa está abrindo e o disco está girando...';
        const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        window.setTimeout(() => {
          detail.textContent = 'Animação concluída. A inicialização automática do jogo depende da próxima etapa de integração do carregador PS2.';
          if (window.AndroidBridge && typeof window.AndroidBridge.openNativeLibrary === 'function') {
            window.AndroidBridge.openNativeLibrary();
          }
          tile.disabled = false;
        }, reducedMotion ? 50 : 3000);
      });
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
    window.alert('PlayStation Ultimate\\nInterface PlayStation Ultimate conectada ao aplicativo Android do Play!. A compatibilidade dos jogos ainda precisa ser testada.');
  });
});
