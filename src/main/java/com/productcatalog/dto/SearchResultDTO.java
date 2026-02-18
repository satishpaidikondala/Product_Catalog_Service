package com.productcatalog.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SearchResultDTO<T> {

    private List<T> items;
    private long total;
    private int skip;
    private int limit;
}
