package com.anglikana.backoffice.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.nio.charset.StandardCharsets;

/**
 * Envoi au-delà des limites multipart (spring.servlet.multipart.* : 2 Mo par fichier, 25 Mo par
 * requête) : Spring refuse la requête avant le contrôleur. La réponse 413 est écrite ici,
 * directement : laissée à /error, qui exige une authentification, elle sortirait en 403. La limite
 * métier de 1 Mo par fichier est contrôlée par l'import et historisée comme erreur de fichier.
 */
@RestControllerAdvice
public class ImportCsvExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<String> fichierTropGros(MaxUploadSizeExceededException exception) {
        return ResponseEntity.status(413)
                .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                .body("Envoi trop volumineux : 2 Mo au plus par fichier et 25 Mo au plus par import.");
    }
}
