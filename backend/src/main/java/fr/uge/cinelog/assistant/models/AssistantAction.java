package fr.uge.cinelog.assistant.models;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;


@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = Add.class, name = "ADD"),
        @JsonSubTypes.Type(value = Remove.class, name = "REMOVE"),
        @JsonSubTypes.Type(value = ChangeStatus.class, name = "CHANGE_STATUS"),
        @JsonSubTypes.Type(value = Rate.class, name = "RATE"),
        @JsonSubTypes.Type(value = Info.class, name = "INFO"),
        @JsonSubTypes.Type(value = Search.class, name = "SEARCH"),
        @JsonSubTypes.Type(value = Similar.class, name = "SIMILAR"),
        @JsonSubTypes.Type(value = Recommend.class, name = "RECOMMEND"),
        @JsonSubTypes.Type(value = ListWatchlist.class, name = "LIST"),
        @JsonSubTypes.Type(value = PersonSearch.class, name = "PERSON"),
        @JsonSubTypes.Type(value = Help.class, name = "HELP"),
        @JsonSubTypes.Type(value = Unknown.class, name = "UNKNOWN")



})
public sealed interface AssistantAction permits Add,Remove,ChangeStatus,Rate,Info,Search,Similar,Recommend,ListWatchlist,PersonSearch,Help,Unknown {



}