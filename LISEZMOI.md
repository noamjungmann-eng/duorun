# DuoRun (Minecraft Java 1.16.1, Fabric)

## Obtenir le .jar
1. Créer un compte GitHub, puis un nouveau dépôt.
2. Y envoyer tout le contenu de ce dossier, y compris `.github` (le plus simple : GitHub Desktop).
3. Onglet Actions > build > attendre la coche verte > télécharger l'artefact `duorun`.
4. Prendre le jar `duorun-1.0.0.jar` (pas un éventuel `-sources`).

## Installer (seulement chez l'hôte)
Fabric Loader pour 1.16.1, puis dans `mods` : `duorun-1.0.0.jar` et Fabric API 0.18.0+build.387-1.16.1.
L'ami peut jouer avec un Minecraft 1.16.1 normal.

## Jouer à distance
Les deux installent Radmin VPN ou Tailscale et rejoignent le même réseau.
L'hôte ouvre son monde au LAN ; l'ami fait « Connexion directe » vers ip-vpn-de-l-hôte:port.

## Commandes
- `/duo seed` ou `/duo seed village shipwreck` : seed filtrée (cliquer pour copier).
  Types : village shipwreck desert_pyramid ruined_portal buried_treasure.
  Créer ensuite un NOUVEAU monde avec cette seed.
- `/duo swap` (60 s) ou `/duo swap 90`
- `/duo coop`
- `/duo option aleatoire|demicoeur|icare|hardcore` (avant de lancer)
- `/duo stop`

## Limites de cette version
- Jamais compilée ni testée en jeu.
- Filtre : positions calculées près de 0,0 ; il ne vérifie ni le butin, ni le type de bastion, ni le biome du Nether, ni la lave.
- Pas d'ELO, matchmaking, splits, pings, ni coop à mondes séparés.
- En cas de redémarrage du jeu, le match en cours est perdu.
