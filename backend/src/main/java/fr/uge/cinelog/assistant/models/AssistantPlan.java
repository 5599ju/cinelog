package fr.uge.cinelog.assistant.models;

import java.util.List;

public record AssistantPlan(List<AssistantAction> actions) {
    public AssistantPlan {
        actions = List.copyOf(actions); //liste immuable pour pas quon la modifie
        //pas besoin de Objects.requirenonnull parrce que copyof(null) retourne aussi un nullpointerexception
    }
}
