package com.anglikana.backoffice.dto;

import java.util.List;

/**
 * Une page d'une collection : ses éléments, le numéro de page (à partir de 0), la taille de page
 * appliquée (après plafonnement) et le nombre total d'éléments.
 *
 * @param <T> type des éléments
 */
public class PageDTO<T> {

    private List<T> elements;
    private int page;
    private int taille;
    private long totalElements;
    private int totalPages;

    public PageDTO() {
    }

    public PageDTO(List<T> elements, int page, int taille, long totalElements, int totalPages) {
        this.elements = elements;
        this.page = page;
        this.taille = taille;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
    }

    public List<T> getElements() { return elements; }
    public void setElements(List<T> elements) { this.elements = elements; }

    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }

    public int getTaille() { return taille; }
    public void setTaille(int taille) { this.taille = taille; }

    public long getTotalElements() { return totalElements; }
    public void setTotalElements(long totalElements) { this.totalElements = totalElements; }

    public int getTotalPages() { return totalPages; }
    public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
}
