package fr.uge.cinelog.title;

// Ce que TitleNameIndex garde d'un titre : lu par TitleRepository.findAllNames, sans synopsis ni castings.
public record TitleName(long id, String title, Long imdbVotes) {}
