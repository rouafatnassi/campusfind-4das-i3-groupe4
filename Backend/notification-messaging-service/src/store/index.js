// Choix du stockage au demarrage : MongoDB (par defaut) ou memoire (demo / tests).
// Le reste du code utilise toujours store.xxx(), sans savoir lequel est actif.

let actif = null;

function utiliser(store) { actif = store; }

function store() {
  if (!actif) throw new Error('Stockage non initialise');
  return actif;
}

module.exports = { utiliser, store };
