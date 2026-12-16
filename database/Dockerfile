# PostgreSQL 16 + PostGIS 3.5 avec les scripts d'initialisation du projet.
#
# Les scripts sont copiés dans l'image plutôt que montés depuis l'hôte : Docker Desktop (Linux) ne
# partage pas tous les dossiers de l'hôte (par exemple un disque externe sous /run/media), et un
# montage non partagé apparaît vide dans le conteneur, sans erreur. Ils sont exécutés par ordre
# alphabétique, uniquement à la création du volume de données (docker compose down -v pour rejouer).
FROM postgis/postgis:16-3.5-alpine

COPY *.sql /docker-entrypoint-initdb.d/
