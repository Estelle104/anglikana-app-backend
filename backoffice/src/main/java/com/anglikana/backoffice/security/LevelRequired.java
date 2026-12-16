package com.anglikana.backoffice.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Niveau minimal du rôle de l'utilisateur connecté ({@code role.niveau} de son clergé). L'échelle est
 * inversée : 1 = Évêque (le plus haut, administrateur), 2 = Archidiacre, 3 = Doyen, 4 = Presbytère,
 * 5 = Katekista, 6 = Diacre. Plus le niveau est grand, plus l'accès est restreint.
 *
 * <p>Accès accordé si le niveau de l'utilisateur est inférieur ou égal à {@link #value()}. Refus (403)
 * si l'utilisateur est anonyme ou désactivé, ou si son niveau est supérieur à {@link #value()}. Un
 * compte sans rôle ({@link UtilisateurConnecte#SANS_NIVEAU}) ne passe que {@link #TOUT_COMPTE}.
 * Se combine avec {@link NeedAuthorisation} : toutes les conditions doivent être remplies.</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LevelRequired {

    /** Tout compte connecté et actif, même sans rôle. */
    int TOUT_COMPTE = Integer.MAX_VALUE;

    int value();
}
