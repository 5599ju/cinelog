package fr.uge.cinelog.assistant.models;

import java.util.List;

public record AssistantPlan(List<AssistantAction> actions) {
    public AssistantPlan {
        actions = actions.stream().distinct().toList();
        //liste immuable pour pas quon la modifie
//pas besoin de Objects.requireNonNull car actions.stream() lance deja NullPointerException si null
//  distinct car elle hallucine et ce repete parfois (petit model arrive tres souvent)
    }
}
