package fr.uge.cinelog.assistant.models;

import fr.uge.cinelog.title.model.TitleType;

// titleType : MOVIE ou SERIE si l'utilisateur l'a precise, null sinon (pas de filtre)
public record Recommend(TitleType titleType) implements AssistantAction {
}
