package fr.uge.cinelog.assistant.models;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.watchlist.model.WatchlistStatus;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AssistantPlanTest {

    @Test
    void planRemovesDuplicatesAndKeepsOrder() {
        var dune = new Add("Dune", WatchlistStatus.TO_WATCH, null);
        var alien = new Remove("Alien");

        var plan = new AssistantPlan(List.of(dune, alien, dune, new Help(), new Help()));

        assertEquals(List.of(dune, alien, new Help()), plan.actions());
    }

    @Test
    void planCopiesTheListGivenToTheConstructor() {
        var actions = new ArrayList<AssistantAction>(List.of(new Help()));
        var plan = new AssistantPlan(actions);
        actions.add(new Unknown());

        assertEquals(List.of(new Help()), plan.actions());
    }

    @Test
    void planActionsAreUnmodifiable() {
        var plan = new AssistantPlan(List.of(new Help()));

        assertThrows(UnsupportedOperationException.class, () -> plan.actions().add(new Unknown()));
    }

    @Test
    void planNullListThrows() {
        assertThrows(NullPointerException.class, () -> new AssistantPlan(null));
    }
}
