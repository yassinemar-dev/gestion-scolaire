package com.gestionscolaire.mapper;

import com.gestionscolaire.dto.EleveListeDto;
import com.gestionscolaire.entity.Inscription;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface EleveMapper {

    @Mapping(target = "id", source = "eleve.id")
    @Mapping(target = "nom", source = "eleve.nom")
    @Mapping(target = "prenom", source = "eleve.prenom")
    @Mapping(target = "codeMassar", source = "eleve.codeMassar")
    @Mapping(target = "classe", source = "classe.nom")
    @Mapping(target = "parentNomComplet", ignore = true)
    EleveListeDto versListeDto(Inscription inscription);
}
