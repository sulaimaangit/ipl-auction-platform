package com.examly.springapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.servlet.ResultActions;

class TeamAndPlayerTests extends ApiTest {

    @Test
    void teamsCanBeCreatedChangedAndDeleted() throws Exception {
        long id = createTeam("RCB", 45000);
        get(organizer, "/api/team/" + id)
                .andExpect(jsonPath("$.name").value("RCB"))
                .andExpect(jsonPath("$.maximumBudget").value(45000.0))
                .andExpect(jsonPath("$.remainingBudget").value(45000.0));

        put(admin, "/api/team/" + id, "{\"name\":\"CSK\",\"maximumBudget\":50000.50}")
                .andExpect(jsonPath("$.name").value("CSK"))
                .andExpect(jsonPath("$.maximumBudget").value(50000.5));

        delete(admin, "/api/team/" + id).andExpect(status().isNoContent());
        get(admin, "/api/team/" + id).andExpect(status().isNotFound());
    }

    @Test
    void teamNamesAreUniqueIgnoringCase() throws Exception {
        long rcb = createTeam("RCB", 1000);
        long csk = createTeam("CSK", 1000);
        String taken = "There is already a team called rcb.";

        post(admin, "/api/team", "{\"name\":\" rcb \",\"maximumBudget\":1000}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(taken));
        put(admin, "/api/team/" + csk, "{\"name\":\"rcb\",\"maximumBudget\":1000}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(taken));
        put(admin, "/api/team/" + rcb, "{\"name\":\"Rcb\",\"maximumBudget\":1000}").andExpect(status().isOk());
    }

    @Test
    void playersCanBeCreatedChangedAndDeleted() throws Exception {
        long id = createPlayer("Virat", 10000);
        put(admin, "/api/player/" + id, player("Kohli", 33, "Batsman", 12000))
                .andExpect(jsonPath("$.name").value("Kohli"))
                .andExpect(jsonPath("$.age").value(33))
                .andExpect(jsonPath("$.sold").value(false));

        delete(admin, "/api/player/" + id).andExpect(status().isNoContent());
        get(admin, "/api/player/" + id).andExpect(status().isNotFound());
    }

    static Stream<String> invalidPlayers() {
        return Stream.of(
                player("", 30, "Batsman", 100),
                player("Virat", 0, "Batsman", 100),
                player("Virat", 30, "batsman", 100),
                player("Virat", 30, "Batsman", 0),
                "{\"name\":\"Virat\"}");
    }

    @ParameterizedTest
    @MethodSource("invalidPlayers")
    void invalidPlayersAreRejected(String json) throws Exception {
        post(admin, "/api/player", json).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void manyPlayersCanBeAddedAtOnceButOnlyIfAllAreValid() throws Exception {
        String virat = player("Virat", 32, "Batsman", 100);
        String nameless = player("", 32, "Batsman", 100);

        post(organizer, "/api/player/import", "{\"players\":[" + virat + "]}").andExpect(status().isForbidden());
        post(admin, "/api/player/import", "{\"players\":[]}").andExpect(status().isBadRequest());
        post(admin, "/api/player/import", "{\"players\":[" + virat + "," + nameless + "]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("players[1].name")));
        get(admin, "/api/player").andExpect(jsonPath("$", hasSize(0)));

        post(admin, "/api/player/import", "{\"players\":[" + virat + "," + player("Bumrah", 30, "Bowler", 200) + "]}")
                .andExpect(status().isCreated());
        get(admin, "/api/player").andExpect(jsonPath("$[*].name", contains("Virat", "Bumrah")));
    }

    @Test
    void assigningAPlayerSpendsTheirBasePrice() throws Exception {
        long team = createTeam("RCB", 1000);
        long player = createPlayer("Virat", 600);

        post(organizer, "/api/organizer/assign-player/" + team + "/" + player, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sold").value(true))
                .andExpect(jsonPath("$.teamName").value("RCB"));

        get(organizer, "/api/team/" + team)
                .andExpect(jsonPath("$.spent").value(600.0))
                .andExpect(jsonPath("$.remainingBudget").value(400.0))
                .andExpect(jsonPath("$.playerCount").value(1));
    }

    @Test
    void teamsCannotGoOverBudget() throws Exception {
        long team = createTeam("RCB", 1000);
        assign(team, createPlayer("Virat", 600)).andExpect(status().isCreated());
        assign(team, createPlayer("Faf", 401)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("RCB only has ₹400 left")));
        assign(team, createPlayer("Siraj", 400)).andExpect(status().isCreated());
    }

    @Test
    void soldPlayersCannotBeAssignedAgain() throws Exception {
        long player = createPlayer("Virat", 600);
        assign(createTeam("RCB", 1000), player).andExpect(status().isCreated());
        assign(createTeam("CSK", 1000), player).andExpect(status().isConflict());
        get(organizer, "/api/player/" + player).andExpect(jsonPath("$.teamName").value("RCB"));
    }

    @Test
    void releasingAPlayerRefundsTheTeam() throws Exception {
        long team = createTeam("RCB", 1000);
        long player = createPlayer("Virat", 600);

        put(organizer, "/api/organizer/release-player/" + player, null).andExpect(status().isConflict());
        assign(team, player);
        put(organizer, "/api/organizer/release-player/" + player, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sold").value(false));

        get(organizer, "/api/team/" + team).andExpect(jsonPath("$.remainingBudget").value(1000.0));
    }

    @Test
    void directSalesAndReleasesAreRecorded() throws Exception {
        long team = createTeam("RCB", 1000);
        long player = createPlayer("Virat", 600);
        assign(team, player).andExpect(status().isCreated());
        put(organizer, "/api/organizer/release-player/" + player, null).andExpect(status().isOk());

        get(null, "/api/auction/squad-changes").andExpect(status().isUnauthorized());
        get(bidderFor(team), "/api/auction/squad-changes")
                .andExpect(jsonPath("$.items[*].type", contains("RELEASE", "DIRECT_SALE")))
                .andExpect(jsonPath("$.items[*].price", contains(600.0, 600.0)))
                .andExpect(jsonPath("$.items[0].playerName").value("Virat"))
                .andExpect(jsonPath("$.items[0].teamName").value("RCB"))
                .andExpect(jsonPath("$.totalPages").value(1));

        // Both are part of the history now.
        delete(admin, "/api/player/" + player).andExpect(status().isConflict());
        delete(admin, "/api/team/" + team).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("has had players")));
    }

    @Test
    void teamsWithPlayersCannotBeDeleted() throws Exception {
        long team = createTeam("RCB", 1000);
        long player = createPlayer("Virat", 600);
        assign(team, player);

        delete(admin, "/api/team/" + team).andExpect(status().isConflict());
        get(admin, "/api/player/" + player).andExpect(status().isOk());
    }

    @Test
    void budgetsCannotDropBelowWhatIsSpent() throws Exception {
        long team = createTeam("RCB", 1000);
        assign(team, createPlayer("Virat", 600));
        put(admin, "/api/team/" + team, "{\"name\":\"RCB\",\"maximumBudget\":599}").andExpect(status().isConflict());
        put(admin, "/api/team/" + team, "{\"name\":\"RCB\",\"maximumBudget\":600}").andExpect(status().isOk());
    }

    @Test
    void adminsSetTheBudgetOfAllTeamsAtOnce() throws Exception {
        long rcb = createTeam("RCB", 1000);
        createTeam("CSK", 5000);
        assign(rcb, createPlayer("Virat", 600));

        put(organizer, "/api/team/budget", "{\"maximumBudget\":3000}").andExpect(status().isForbidden());
        put(admin, "/api/team/budget", "{\"maximumBudget\":0}").andExpect(status().isBadRequest());
        put(admin, "/api/team/budget", "{\"maximumBudget\":3000}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].maximumBudget", contains(3000.0, 3000.0)))
                .andExpect(jsonPath("$[*].remainingBudget", contains(3000.0, 2400.0)));
    }

    @Test
    void noBudgetChangesWhenOneTeamHasAlreadySpentMore() throws Exception {
        long rcb = createTeam("RCB", 1000);
        createTeam("CSK", 5000);
        assign(rcb, createPlayer("Virat", 600));

        put(admin, "/api/team/budget", "{\"maximumBudget\":599}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("RCB")))
                .andExpect(jsonPath("$.detail").value(not(containsString("CSK"))));
        get(admin, "/api/team").andExpect(jsonPath("$[*].maximumBudget", contains(5000.0, 1000.0)));
    }

    @Test
    void deletingATeamLeavesItsBiddersWithoutATeam() throws Exception {
        long team = createTeam("RCB", 1000);
        String bidder = bidderFor(team);
        delete(admin, "/api/team/" + team).andExpect(status().isNoContent());
        get(bidder, "/api/user/me").andExpect(status().isOk()).andExpect(jsonPath("$.teamId").isEmpty());
    }

    @Test
    void unsoldPlayersCanBeFilteredByCategory() throws Exception {
        get(organizer, "/api/organizer/unsold-players").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        createPlayer("Virat", 100);
        post(admin, "/api/player", player("Bumrah", 30, "Bowler", 100));
        assign(createTeam("RCB", 1000), createPlayer("Sold", 100));

        get(organizer, "/api/organizer/unsold-players?category=All").andExpect(jsonPath("$", hasSize(2)));
        get(organizer, "/api/organizer/unsold-players?category=Bowler").andExpect(jsonPath("$", hasSize(1)));
        get(organizer, "/api/organizer/player-list/category/All").andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void squadsHaveAMaximumSize() throws Exception {
        long team = createTeam("RCB", 1000);
        assign(team, createPlayer("A", 100)).andExpect(status().isCreated());
        assign(team, createOverseasPlayer("B", 100)).andExpect(status().isCreated());
        assign(team, createOverseasPlayer("C", 100)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("RCB cannot have more than 1 overseas players."));
        assign(team, createPlayer("D", 100)).andExpect(status().isCreated());
        assign(team, createPlayer("E", 100)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("RCB cannot have more than 3 players."));

        get(organizer, "/api/team/" + team).andExpect(jsonPath("$.playerCount").value(3))
                .andExpect(jsonPath("$.overseasCount").value(1));
        get(organizer, "/api/team/limits").andExpect(jsonPath("$.maxPlayers").value(3))
                .andExpect(jsonPath("$.maxOverseas").value(1));
    }

    @Test
    void simultaneousPurchasesCannotOverspend() throws Exception {
        long team = createTeam("RCB", 1000);
        List<Long> players = List.of(createPlayer("A", 600), createPlayer("B", 600), createPlayer("C", 600));

        List<Callable<Integer>> purchases = players.stream()
                .<Callable<Integer>>map(player -> () -> assign(team, player).andReturn().getResponse().getStatus())
                .toList();

        assertThat(runTogether(purchases)).containsExactlyInAnyOrder(201, 409, 409);
    }

    private ResultActions assign(long team, long player) throws Exception {
        return post(organizer, "/api/organizer/assign-player/" + team + "/" + player, null);
    }

    static <T> List<T> runTogether(List<Callable<T>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<T> results = new ArrayList<>();
            for (Future<T> future : pool.invokeAll(tasks)) {
                results.add(future.get());
            }
            return results;
        } finally {
            pool.shutdown();
        }
    }
}
