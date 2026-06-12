package com.examen.musicapp.mapper;

import com.examen.musicapp.dto.ChansonRequest;
import com.examen.musicapp.dto.ChansonResponse;
import com.examen.musicapp.entity.Chanson;
import org.mapstruct.*;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ChansonMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "artiste", ignore = true)
    @Mapping(target = "album", ignore = true)
    @Mapping(target = "fichierMp3", ignore = true)
    @Mapping(target = "nombreEcoutes", ignore = true)
    @Mapping(target = "duree", ignore = true)
    @Mapping(target = "numeroOrdre", ignore = true)
    Chanson toEntity(ChansonRequest request);

    @Mapping(target = "albumId",    expression = "java(chanson.getAlbum() != null ? chanson.getAlbum().getId() : null)")
    @Mapping(target = "titreAlbum", expression = "java(chanson.getAlbum() != null ? chanson.getAlbum().getTitre() : null)")
    @Mapping(target = "artisteId",  expression = "java(chanson.getArtiste() != null ? chanson.getArtiste().getId() : null)")
    @Mapping(target = "nomArtiste", expression = "java(chanson.getArtiste() != null ? chanson.getArtiste().getNom() : null)")
    @Mapping(target = "hasMp3",     expression = "java(chanson.getFichierMp3() != null && !chanson.getFichierMp3().isEmpty())")
    ChansonResponse toResponse(Chanson chanson);

    List<ChansonResponse> toResponseList(List<Chanson> chansons);
}