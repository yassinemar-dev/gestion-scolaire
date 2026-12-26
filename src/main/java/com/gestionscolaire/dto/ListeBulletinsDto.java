package com.gestionscolaire.dto;

import java.util.List;

public class ListeBulletinsDto {

    private final List<SelectionBulletinDto> eleves;
    private final List<ElementPaginationDto> pagination;
    private final String q;
    private final int page;
    private final int totalPages;
    private final long totalElements;

    public ListeBulletinsDto(List<SelectionBulletinDto> eleves, List<ElementPaginationDto> pagination,
                             String q, int page, int totalPages, long totalElements) {
        this.eleves = eleves;
        this.pagination = pagination;
        this.q = q;
        this.page = page;
        this.totalPages = totalPages;
        this.totalElements = totalElements;
    }

    public List<SelectionBulletinDto> getEleves() {
        return eleves;
    }

    public List<ElementPaginationDto> getPagination() {
        return pagination;
    }

    public String getQ() {
        return q;
    }

    public int getPage() {
        return page;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public String getDebutFormate() {
        if (totalElements == 0) {
            return "0";
        }
        return formater(page * 10L + 1);
    }

    public String getFinFormate() {
        return formater(Math.min(totalElements, (page + 1) * 10L));
    }

    public String getTotalElementsFormate() {
        return formater(totalElements);
    }

    private String formater(long valeur) {
        return String.valueOf(valeur).replaceAll("(\\d)(?=(\\d{3})+$)", "$1 ");
    }
}
