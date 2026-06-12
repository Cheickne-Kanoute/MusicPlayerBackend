package com.examen.musicapp.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChansonResponse {
    private Long id;
    private String titre;
    private int duree;
    private int numeroOrdre;
    private Long albumId;        // ID de l'album (peut être null)
    private String titreAlbum;   // Titre de l'album (peut être null)
    private Long artisteId;      // ID de l'artiste direct
    private String nomArtiste;   // Nom de l'artiste
    private String fichierMp3;
    private boolean hasMp3;
    private int nombreEcoutes;
}