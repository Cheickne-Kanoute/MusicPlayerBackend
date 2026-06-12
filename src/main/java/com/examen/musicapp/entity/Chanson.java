package com.examen.musicapp.entity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "chansons")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class Chanson {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titre;

    private int duree;        // Durée en secondes (optionnel)

    private int numeroOrdre;  // Position dans l'album (optionnel)

    // Relation directe avec l'artiste (obligatoire)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artiste_id", nullable = false)
    private Artiste artiste;

    // Une chanson appartient à un album (optionnel)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "album_id")
    private Album album;

    private String fichierMp3;  // Chemin du fichier MP3 sur le disque

    @Builder.Default
    @Column(nullable = false, columnDefinition = "int default 0")
    private int nombreEcoutes = 0; // Compteur d'écoutes
}
