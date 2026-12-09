package br.edu.uea.locadora.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public class PaginationUtils {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public static Pageable criarPageable(int page, int size, Sort sort) {
        int pagina = Math.max(page, 0);
        int tamanho = size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        Sort sortComDesempate = (sort != null && sort.isSorted())
                ? sort.and(Sort.by("codigo").ascending())
                : Sort.by("codigo").ascending();
        return PageRequest.of(pagina, tamanho, sortComDesempate);
    }
}
