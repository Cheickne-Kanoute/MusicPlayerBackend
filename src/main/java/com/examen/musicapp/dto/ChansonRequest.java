package com.examen.musicapp.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChansonRequest {
    private String titre;       // Obligatoire
    private Long artisteId;     // Obligatoire
    private Long albumId;       // Optionnel
}