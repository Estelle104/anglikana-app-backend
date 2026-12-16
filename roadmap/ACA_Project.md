

## Sprint 0 ( 03 Août \- 07 Août 2026 )

objectif : Mise en place du projet

1. initialisation projet  
   1. Angular  
   2. Spring-boot  
   3. Flutter  
2. Conception de la base de donnée

N.B : postgresql obligatoire, utilisation de supabase au plus tard

## Sprint 1 ( 10 Août \- 14 Août 2026 )

3. Back Office ( React \+ SpringBoot \+ PostgreSQL )  
   Objectif : Gestion des données principales   
- L’ administrateur doit s’authentifier pour que la page soit sécurisé car les données sont confidentiels  
- CRUD pour la gestion des hiérarchies(clergé, diocèses)  
  1. authentification(JSON Web Token)  
     1. login  
     2. logout  
     3. création de compte  
  2. CRUD  
     1. diocèses  
     2. région  
     3. district  
     4. paroisse  
     5. fiangonana  
     6. clergé  
     7. administrateur  
     8. bien/resources

  N.B : Dans l’interface d’insertion d’églises, on peut cliquer sur une carte pour la saisie du coordonnée, ou bien une saisie manuelle par 2 champs latitude et longitude


4. Front Office ( Dart Flutter \+ SQLite)  
   Objectif : Carte mobile  
   1. carte interactive  
      1. affichage de la carte   
      2. barre de recherche eglise et ressource

   N.B : Zoom après validation de recherche 

      3. filtre   
         1. diocèse  
         2. région  
         3. district  
         4. paroisse  
         5. eglise ( si on filtre par l'eglise, on affiche les ressources,sinon  eglise uniquement )

## Sprint 2 ( 17 Août \- 21 Août 2026 )

5. Back Office ( React \+ SpringBoot \+ PostgreSQL )

**Objectif : Consultation, vérification et visualisation des données selon la hiérarchie ecclésiastique.**

Le Back Office doit permettre à l'administrateur de consulter les données enregistrées et de vérifier leur cohérence à travers un tableau de bord hiérarchique.

1. Tableau de bord   
   1. nb d’églises dans chaque diocèses, région, district, paroisse  
      2. nb de clergé dans chaque diocèses, région, district, paroisse

NB : il y a d’abord une liste des diocèses, quand on clique sur une diocèses il y a deux options : 

- voir tableau de bord ( 3.a )  
- voir les districts \+ nb district  
- …  ( récursif ) 

Diocèse   
↓  
 	Régions  
↓   
Districts   
↓   
Paroisses  
↓  
Églises  
↓  
Ressources

6. Front Office ( Dart Flutter \+ SQLite)

**Objectif : Consultation cartographique des données géographiques et navigation dans la hiérarchie ecclésiastique en mode hors ligne.**

L'application mobile doit permettre à l'utilisateur de rechercher et consulter les différentes entités géographiques à partir d'une carte interactive.

1. carte interactive  
   1. rechercher diocèse, région, district  
      1. affichage de la carte QGIS après avoir valider la recherche  
         2. il faut que les églises soient dans le polygone du QGIS

## Sprint 3 ( 16 novembre \- 20 novembre 2026 )

**Objectif : Gestion des responsabilités et consultation détaillée des données ecclésiastiques.**

7. Back Office ( React \+ SpringBoot \+ PostgreSQL )  
   1. Gestion des rôles  
      1. voici les administrateurs possibles(par ordre)  
         1. Évêque (responsable diocèses)  
         2. Archidiacre (responsable région)  
         3. Doyen (responsable district)  
         4. Presbytère (responsable paroisse)  
         5. Katekista (responsable église)  
      2. attributtion  
         1. L'Évêque gère son propres diocèses et tout ce qui est dans ce diocèses  
         2. …   
8. Front Office ( Dart Flutter \+ SQLite)+  
   1. carte interactive  
      1. affichage des détails de chaque églises  
         1. nom  
         2. localisation  
         3. photo  
         4. historique  
         5. horaire cultes(plusieurs)  
         6. responsable actuel  
         7. page facebook

N.B : Affichage des détails après avoir cliqué une église

2. affichage des détails des clergés  
   1. nom  
      2. photo  
         3. téléphone  
         4. email

N.B : Affichage des détails après avoir cliqué un clergé dans le détail de l’église

## Sprint 4 ( 7 Décembre \- 17 Décembre 2026 )

9. Back Office ( React \+ SpringBoot \+ PostgreSQL )  
   1. Import csv   
      1. diocèses  
      2. région  
      3. district  
      4. paroisse  
      5. fiangonana  
      6. clergé  
      7. administrateur  
      8. bien/resources

lien donnée réelle : [ACA data v1](https://docs.google.com/spreadsheets/d/182cx48C993P1OiRVnYgGmHPyaBsdxmlpZLfsZVsQmUE/edit?hl=fr&gid=0#gid=0)  
Veuillez ne pas modifier les données existantes, les données sont confidentielles

10. Front Office ( Dart Flutter \+ SQLite)  
    1. Version multilingue

N.B : switch pour la sélection du langue, langue par défaut “malagasy”

1. français  
   2. anglais  
      3. malagasy  
11. Intégration  
1. Exportation de la base de données depuis le back-office.  
2. Récupération des données PostgreSQL et migration vers la base de données SQLite.  
3. Vérification et tests sur mobile des données importées depuis PostgreSQL.