package com.anglikana.backoffice.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.nio.charset.StandardCharsets;

/**
 * Fichier envoyé au-delà de la limite multipart (spring.servlet.multipart.*, 2 Mo) : Spring refuse
 * la requête avant le contrôleur. La réponse 413 est écrite ici, directement : laissée à /error,
 * qui exige une authentification, elle sortirait en 403.
 */
@RestControllerAdvice
public class ImportCsvExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<String> fichierTropGros(MaxUploadSizeExceededException exception) {
        return ResponseEntity.status(413)
                .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                .body("Fichier trop volumineux : 1 Mo au maximum.");
    }
}
