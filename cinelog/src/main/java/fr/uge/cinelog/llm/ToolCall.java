package fr.uge.cinelog.llm;

public sealed interface ToolCall permits AddToWatchlist, RemoveFromWatchlist, SetWatchlistStatus, RateTitle {

}
