package com.example.demo.batch;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CatalogCsvRow {
    private String sku;
    private String name;
    private String price;
    private String quantity;
}