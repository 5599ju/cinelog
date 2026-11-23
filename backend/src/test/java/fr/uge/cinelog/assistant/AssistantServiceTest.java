package fr.uge.cinelog.assistant;

import static fr.uge.cinelog.Catalog.*;
import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.Catalog;
import fr.uge.cinelog.TestApp;
import fr.uge.cinelog.assistant.AssistantDto.AssistantRequest;
import fr.uge.cinelog.assistant.AssistantDto.ChoiceRequest;
import fr.uge.cinelog.assistant.AssistantDto.PersonChoiceRequest;
import fr.uge.cinelog.assistant.AssistantDto.RecommendAnyRequest;
import fr.uge.cinelog.assistant.models.Add;
import fr.uge.cinelog.assistant.models.AssistantPlan;
import fr.uge.cinelog.assistant.models.Info;
import fr.uge.cinelog.assistant.models.Rate;
import fr.uge.cinelog.assistant.models.Remove;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import tools.jackson.databind.json.JsonMapper;
import fr.uge.cinelog.chat.ChatDto.MessageDto;
import fr.uge.cinelog.chat.ChatService;
import fr.uge.cinelog.chat.model.ChatRole;
import fr.uge.cinelog.user.User;
import fr.uge.cinelog.user.UserRepository;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AssistantServiceTest {

    private TestApp app;
    private AssistantService service;
    private ChatService chat;
    private long userId;

    @BeforeAll
    void start() {
        app = new TestApp("assistantservice");
        service = app.bean(AssistantService.class);
        chat = app.bean(ChatService.class);
        Catalog.insert(app);
    }

    @AfterAll
    void stop() {
        app.close();
    }

    @BeforeEach
    void clean() {
        app.sql("delete from chat_message", "delete from chat_conversation", "delete from watchlist", "delete from app_user");
        userId = app.bean(UserRepository.class).saveAndFlush(new User("alice")).getId();
    }

    private List<ChatRole> roles() {
        return chat.history(userId, null).stream().map(MessageDto::role).toList();
    }


    @Test
    void chooseReturnsResponse() {
        var response = service.choose(userId, new ChoiceRequest(new Info("Inception"), INCEPTION));

        assertAll(
                () -> assertEquals(List.of("Voici les informations sur Inception."), response.messages()),
                () -> assertEquals("Inception", response.titles().getFirst().title()),
                () -> assertTrue(response.choices().isEmpty()));
    }

    @Test
    void chooseSavesTheAnswerInHistory() {
        service.choose(userId, new ChoiceRequest(new Info("Inception"), INCEPTION));

        var history = chat.history(userId, null);
        assertAll(
                () -> assertEquals(List.of(ChatRole.ASSISTANT), roles()),
                () -> assertTrue(history.getFirst().content().contains("Voici les informations sur Inception.")));
    }

    @Test
    void chooseUnknownUserThrows404() {
        var e = assertThrows(ResponseStatusException.class,
                () -> service.choose(999, new ChoiceRequest(new Info("Inception"), INCEPTION)));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }


    @Test
    void choosePersonReturnsHisTitles() {
        var response = service.choosePerson(userId, new PersonChoiceRequest(CHRISTOPHER_NOLAN));

        assertAll(
                () -> assertEquals(List.of("Titres de Christopher Nolan :"), response.messages()),
                () -> assertEquals(2, response.titles().size()),
                () -> assertEquals(List.of(ChatRole.ASSISTANT), roles()));
    }

    @Test
    void recommendAnyWithoutLikedTitle() {
        var response = service.recommendAny(userId, new RecommendAnyRequest(null));

        assertEquals(List.of("Note des titres que tu as vus (4 ou 5 étoiles) pour que je puisse te recommander."),
                response.messages());
    }

    @Test
    void askSavesQuestionAndAnswer() {
        var response = service.ask(userId, new AssistantRequest("tu sais faire quoi ?"));

        assertAll(
                () -> assertFalse(response.messages().isEmpty()),
                () -> assertEquals(List.of(ChatRole.USER, ChatRole.ASSISTANT), roles()),
                () -> assertEquals("tu sais faire quoi ?", chat.history(userId, null).getFirst().content()));
    }

    private AssistantPlan plan(String json) {
        var mapper = app.bean(JsonMapper.class);
        return mapper.treeToValue(AssistantService.oneTitlePerAction(mapper.readTree(json)), AssistantPlan.class);
    }

    @Test
    void severalTitlesGiveOneActionEach() {
        var plan = plan("""
                {"actions":[{"type":"ADD","titles":["Interstellar","Inception","Titanic"],"status":"TO_WATCH","watchedAt":null}]}""");

        assertEquals(List.of(new Add("Interstellar", WatchlistStatus.TO_WATCH, null),
                new Add("Inception", WatchlistStatus.TO_WATCH, null),
                new Add("Titanic", WatchlistStatus.TO_WATCH, null)), plan.actions());
    }

    @Test
    void actionsWithoutTitlesAreKeptInOrder() {
        var plan = plan("""
                {"actions":[{"type":"RATE","title":"Titanic","rating":4},{"type":"REMOVE","titles":["Avatar"]}]}""");

        assertEquals(List.of(new Rate("Titanic", 4), new Remove("Avatar")), plan.actions());
    }
}
