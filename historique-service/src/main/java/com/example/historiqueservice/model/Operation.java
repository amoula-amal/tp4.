
package com.example.historiqueservice.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Operation {

    private Integer id;
    private String operateur;
    private Integer a;
    private Integer b;
    private Double resultat;
}
