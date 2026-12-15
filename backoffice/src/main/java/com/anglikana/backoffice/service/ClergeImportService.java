package com.anglikana.backoffice.service;

import com.anglikana.backoffice.dto.ImportRapportDTO;
import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.Role;
import com.anglikana.backoffice.repository.ClergeRepository;
import com.anglikana.backoffice.repository.RoleRepository;
import com.anglikana.backoffice.repository.VerrouImportRepository;
import com.anglikana.backoffice.service.LecteurCsv.LigneCsv;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Import CSV du clergé : chaque ligne du fichier crée un membre du clergé actif (etat = 1).
 *
 * <p>L'import est <b>tout ou rien</b> : toutes les lignes sont d'abord contrôlées sans rien écrire ;
 * à la moindre erreur, le rapport liste les erreurs et aucune ligne n'est créée. Il ne fait que
 * créer : une ligne qui correspond à un membre déjà présent (même nom et prénom, même téléphone ou
 * même e-mail) est une erreur, jamais une mise à jour. Les membres supprimés (etat = -1) sont
 * ignorés.</p>
 *
 * <p>Colonnes : id (ignoré, l'identifiant est généré), nom, prenom, date_naissance (jj/mm/aaaa),
 * hierarchie (nom du rôle de role_id), telephone (mobile malgache, enregistré sous la forme
 * +261 34 12 345 67), email, role_id (identifiant d'un rôle existant).</p>
 */
@Service
public class ClergeImportService {

    public static final List<String> COLONNES = List.of(
            "id", "nom", "prenom", "date_naissance", "hierarchie", "telephone", "email", "role_id");

    private static final int LONGUEUR_NOM = 100;
    private static final int LONGUEUR_EMAIL = 150;

    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern TELEPHONE = Pattern.compile("(?:0|\\+261)(3[2-9]\\d{7})");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[A-Za-z]{2,}");
    private static final Pattern ESPACES = Pattern.compile("[\\s\\u00A0]+");
    private static final Pattern MARQUES_DIACRITIQUES = Pattern.compile("\\p{M}+");

    static final String REGLE_OBLIGATOIRE = "Valeur obligatoire";
    static final String REGLE_DOUBLON_FICHIER = "Doublon dans le fichier";
    static final String REGLE_DOUBLON_BASE = "Déjà présent en base (l'import ne modifie pas les données existantes)";
    static final String COLONNES_NOM_PRENOM = "nom, prenom";

    private final ClergeRepository clergeRepository;
    private final RoleRepository roleRepository;
    private final VerrouImportRepository verrouImportRepository;

    public ClergeImportService(ClergeRepository clergeRepository,
                               RoleRepository roleRepository,
                               VerrouImportRepository verrouImportRepository) {
        this.clergeRepository = clergeRepository;
        this.roleRepository = roleRepository;
        this.verrouImportRepository = verrouImportRepository;
    }

    /**
     * Contrôle le fichier puis, s'il ne contient aucune erreur et que ce n'est pas une simulation,
     * crée une ligne de clergé par ligne du fichier, dans une seule transaction.
     *
     * @param fichier    fichier CSV (UTF-8, séparateur virgule, en-tête obligatoire)
     * @param simulation vrai pour seulement contrôler le fichier, sans rien écrire
     * @return le rapport ; nombreErreurs &gt; 0 signifie que rien n'a été écrit
     * @throws ImportCsvException si le fichier est refusé dans son ensemble (400 ou 413)
     */
    @Transactional
    public ImportRapportDTO importer(MultipartFile fichier, boolean simulation) {
        List<LigneCsv> lignes = LecteurCsv.lire(fichier, COLONNES);
        Map<Integer, Role> roles = roleRepository.findAll().stream()
                .collect(Collectors.toMap(Role::getId, Function.identity()));

        CollecteurErreursImport erreurs = new CollecteurErreursImport();
        List<LigneValidee> validees = new ArrayList<>();
        for (LigneCsv ligne : lignes) {
            LigneValidee validee = valider(ligne, roles, erreurs);
            if (validee != null) {
                validees.add(validee);
            }
        }
        signalerDoublonsInternes(validees, erreurs);

        boolean ecriturePossible = erreurs.estVide() && !simulation;
        if (ecriturePossible) {
            // Pris avant la lecture de la base : un import concurrent ne peut plus écrire entre
            // le contrôle des doublons et l'écriture.
            verrouImportRepository.verrouiller(VerrouImportRepository.CLE_IMPORT_CLERGE);
        }
        signalerDoublonsEnBase(validees, erreurs);

        ImportRapportDTO rapport = new ImportRapportDTO();
        rapport.setLignesLues(lignes.size());
        rapport.setSimulation(simulation);
        rapport.setNombreErreurs(erreurs.getTotal());
        rapport.setErreurs(erreurs.versDTO());

        if (erreurs.estVide() && !simulation) {
            List<Clerge> clerges = validees.stream().map(LigneValidee::clerge).toList();
            clergeRepository.saveAll(clerges);
            rapport.setLignesCreees(clerges.size());
        }
        return rapport;
    }

    // ------------------------------------------------------------------ Contrôle d'une ligne

    /** Contrôle une ligne ; renvoie null si elle n'a pas le bon nombre de champs. */
    private LigneValidee valider(LigneCsv ligne, Map<Integer, Role> roles, CollecteurErreursImport erreurs) {
        int numero = ligne.getNumero();
        if (!ligne.isChampsConformes()) {
            erreurs.ajouter(null, "Nombre de champs différent de celui de l'en-tête ("
                    + COLONNES.size() + " colonnes)", numero);
            return null;
        }

        String nom = normaliserTexte(ligne.valeur("nom"));
        if (nom == null) {
            erreurs.ajouter("nom", REGLE_OBLIGATOIRE, numero);
        } else if (nom.length() > LONGUEUR_NOM) {
            erreurs.ajouter("nom", LONGUEUR_NOM + " caractères au maximum", numero);
        }

        String prenom = normaliserTexte(ligne.valeur("prenom"));
        if (prenom != null && prenom.length() > LONGUEUR_NOM) {
            erreurs.ajouter("prenom", LONGUEUR_NOM + " caractères au maximum", numero);
        }

        LocalDate dateNaissance = null;
        String date = normaliserTexte(ligne.valeur("date_naissance"));
        if (date != null) {
            try {
                dateNaissance = LocalDate.parse(date, FORMAT_DATE);
                if (dateNaissance.isAfter(LocalDate.now())) {
                    erreurs.ajouter("date_naissance", "Date dans le futur", numero);
                }
            } catch (DateTimeParseException e) {
                erreurs.ajouter("date_naissance", "Date invalide (format attendu : jj/mm/aaaa)", numero);
            }
        }

        Role role = validerRole(normaliserTexte(ligne.valeur("role_id")), roles, numero, erreurs);

        String hierarchie = normaliserTexte(ligne.valeur("hierarchie"));
        if (hierarchie == null) {
            erreurs.ajouter("hierarchie", REGLE_OBLIGATOIRE, numero);
        } else if (role != null && !cleComparaison(hierarchie).equals(cleComparaison(role.getNom()))) {
            erreurs.ajouter("hierarchie", "Ne correspond pas au rôle désigné par role_id "
                    + "(attendu : le nom de ce rôle)", numero);
        }

        String telephone = null;
        String valeurTelephone = normaliserTexte(ligne.valeur("telephone"));
        if (valeurTelephone != null) {
            telephone = normaliserTelephone(valeurTelephone);
            if (telephone == null) {
                erreurs.ajouter("telephone", "Format invalide (attendu : mobile malgache, "
                        + "03X XX XXX XX ou +261 3X XX XXX XX)", numero);
            }
        }

        String email = normaliserTexte(ligne.valeur("email"));
        if (email != null) {
            email = email.toLowerCase(Locale.ROOT);
            if (!EMAIL.matcher(email).matches()) {
                erreurs.ajouter("email", "Format invalide (attendu : nom@domaine.tld)", numero);
            } else if (email.length() > LONGUEUR_EMAIL) {
                erreurs.ajouter("email", LONGUEUR_EMAIL + " caractères au maximum", numero);
            }
        }

        Clerge clerge = Clerge.builder()
                .nom(nom)
                .prenom(prenom)
                .dateNaissance(dateNaissance)
                // Forme canonique : le nom du rôle, tel qu'il est écrit dans la table role.
                .hierarchie(role != null ? role.getNom() : hierarchie)
                .telephone(telephone)
                .email(email)
                .role(role)
                .build();
        return new LigneValidee(numero, clerge);
    }

    private static Role validerRole(String valeur, Map<Integer, Role> roles, int numero,
                                    CollecteurErreursImport erreurs) {
        if (valeur == null) {
            erreurs.ajouter("role_id", REGLE_OBLIGATOIRE, numero);
            return null;
        }
        Integer roleId;
        try {
            roleId = Integer.valueOf(valeur);
        } catch (NumberFormatException e) {
            erreurs.ajouter("role_id", "Doit être un nombre entier", numero);
            return null;
        }
        Role role = roles.get(roleId);
        if (role == null) {
            erreurs.ajouter("role_id", "Rôle inconnu (identifiants existants : "
                    + roles.keySet().stream().sorted().map(String::valueOf).collect(Collectors.joining(", "))
                    + ")", numero);
        }
        return role;
    }

    // ------------------------------------------------------------------ Doublons

    private static void signalerDoublonsInternes(List<LigneValidee> lignes, CollecteurErreursImport erreurs) {
        for (CleDoublon cle : CleDoublon.values()) {
            Map<String, List<Integer>> parValeur = new LinkedHashMap<>();
            for (LigneValidee ligne : lignes) {
                String valeur = cle.extraire(ligne.clerge());
                if (valeur != null) {
                    parValeur.computeIfAbsent(valeur, k -> new ArrayList<>()).add(ligne.numero());
                }
            }
            parValeur.values().stream()
                    .filter(numeros -> numeros.size() > 1)
                    .flatMap(List::stream)
                    .forEach(numero -> erreurs.ajouter(cle.colonne, REGLE_DOUBLON_FICHIER, numero));
        }
    }

    private void signalerDoublonsEnBase(List<LigneValidee> lignes, CollecteurErreursImport erreurs) {
        if (lignes.isEmpty()) {
            return;
        }
        // Membres actifs uniquement : @SQLRestriction("etat = 1") exclut les membres supprimés.
        List<Clerge> existants = clergeRepository.findAll();
        Map<CleDoublon, Set<String>> valeursExistantes = new HashMap<>();
        for (CleDoublon cle : CleDoublon.values()) {
            Set<String> valeurs = new HashSet<>();
            for (Clerge existant : existants) {
                String valeur = cle.extraire(existant);
                if (valeur != null) {
                    valeurs.add(valeur);
                }
            }
            valeursExistantes.put(cle, valeurs);
        }
        for (LigneValidee ligne : lignes) {
            for (CleDoublon cle : CleDoublon.values()) {
                String valeur = cle.extraire(ligne.clerge());
                if (valeur != null && valeursExistantes.get(cle).contains(valeur)) {
                    erreurs.ajouter(cle.colonne, REGLE_DOUBLON_BASE, ligne.numero());
                }
            }
        }
    }

    /** Critères de doublon : il suffit qu'un seul corresponde. */
    private enum CleDoublon {
        NOM_PRENOM(COLONNES_NOM_PRENOM) {
            @Override
            String extraire(Clerge clerge) {
                if (clerge.getNom() == null) {
                    return null;
                }
                return cleComparaison(clerge.getNom()) + "|" + cleComparaison(clerge.getPrenom());
            }
        },
        TELEPHONE("telephone") {
            @Override
            String extraire(Clerge clerge) {
                return chiffresTelephone(clerge.getTelephone());
            }
        },
        EMAIL("email") {
            @Override
            String extraire(Clerge clerge) {
                String email = normaliserTexte(clerge.getEmail());
                return email != null ? email.toLowerCase(Locale.ROOT) : null;
            }
        };

        private final String colonne;

        CleDoublon(String colonne) {
            this.colonne = colonne;
        }

        abstract String extraire(Clerge clerge);
    }

    // ------------------------------------------------------------------ Normalisation

    /** Espaces de début et de fin retirés, espaces intérieurs réduits à un seul ; vide → null. */
    static String normaliserTexte(String valeur) {
        if (valeur == null) {
            return null;
        }
        String texte = ESPACES.matcher(valeur).replaceAll(" ").strip();
        return texte.isEmpty() ? null : texte;
    }

    /** Forme de comparaison : sans accents, en minuscules, espaces réduits ; null → "". */
    static String cleComparaison(String valeur) {
        String texte = normaliserTexte(valeur);
        if (texte == null) {
            return "";
        }
        String sansAccents = MARQUES_DIACRITIQUES.matcher(Normalizer.normalize(texte, Normalizer.Form.NFD))
                .replaceAll("");
        return sansAccents.toLowerCase(Locale.ROOT);
    }

    /**
     * Mobile malgache (préfixe 032 à 039), saisi en 034 12 345 67 ou +261 34 12 345 67, espaces
     * libres, mis sous la forme +261 34 12 345 67.
     *
     * @return null si le numéro n'a pas ce format
     */
    static String normaliserTelephone(String valeur) {
        if (valeur == null) {
            return null;
        }
        Matcher matcher = TELEPHONE.matcher(ESPACES.matcher(valeur).replaceAll(""));
        if (!matcher.matches()) {
            return null;
        }
        String n = matcher.group(1);
        return "+261 " + n.substring(0, 2) + " " + n.substring(2, 4) + " " + n.substring(4, 7) + " " + n.substring(7);
    }

    /**
     * Chiffres d'un numéro, préfixe national remplacé par 261, pour comparer des numéros saisis
     * dans des formats différents (ceux déjà en base ne sont pas tous normalisés).
     *
     * @return null si le numéro est vide
     */
    static String chiffresTelephone(String valeur) {
        if (valeur == null) {
            return null;
        }
        String chiffres = valeur.replaceAll("\\D", "");
        if (chiffres.isEmpty()) {
            return null;
        }
        if (chiffres.length() == 10 && chiffres.startsWith("0")) {
            return "261" + chiffres.substring(1);
        }
        return chiffres;
    }

    /** Ligne contrôlée et membre du clergé qu'elle créera. */
    private record LigneValidee(int numero, Clerge clerge) {
    }
}
