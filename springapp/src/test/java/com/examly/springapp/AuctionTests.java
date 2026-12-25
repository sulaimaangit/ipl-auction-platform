package com.examly.springapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.ResultActions;

import com.examly.springapp.service.AuctionService;

class AuctionTests extends ApiTest {

    @Autowired
    AuctionService auctionService;
    @LocalServerPort
    int port;

    @Test
    void theHighestBidderGetsThePlayerAtTheirBid() throws Exception {
        long rcb = createTeam("RCB", 5000);
        String rcbBidder = bidderFor(rcb);
        String cskBidder = bidderFor(createTeam("CSK", 5000));
        long player = createPlayer("Virat", 1000);
        long auction = start(player);

        bid(rcbBidder, auction, 1000).andExpect(status().isCreated())
                .andExpect(jsonPath("$.minimumNextBid").value(1100.0));
        bid(cskBidder, auction, 1100).andExpect(status().isCreated());
        bid(rcbBidder, auction, 2500).andExpect(status().isCreated());
        post(organizer, "/api/auction/" + auction + "/close", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SOLD"));

        get(rcbBidder, "/api/player/" + player)
                .andExpect(jsonPath("$.teamName").value("RCB"))
                .andExpect(jsonPath("$.soldPrice").value(2500.0));
        get(rcbBidder, "/api/team/" + rcb).andExpect(jsonPath("$.remainingBudget").value(2500.0));
        get(rcbBidder, "/api/auction/" + auction).andExpect(jsonPath("$.bids", hasSize(3)))
                .andExpect(jsonPath("$.bids[0].amount").value(2500.0));
        get(rcbBidder, "/api/auction/history")
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].playerName").value("Virat"))
                .andExpect(jsonPath("$.items[0].teamName").value("RCB"))
                .andExpect(jsonPath("$.items[0].finalPrice").value(2500.0));
    }

    @Test
    void bidsMustFollowTheRules() throws Exception {
        long rcb = createTeam("RCB", 1500);
        String rcbBidder = bidderFor(rcb);
        String cskBidder = bidderFor(createTeam("CSK", 5000));
        long auction = start(createPlayer("Virat", 1000));

        bid(rcbBidder, auction, 999).andExpect(status().isConflict());
        bid(rcbBidder, auction, 1000).andExpect(status().isCreated());
        bid(rcbBidder, auction, 1200).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("already has the highest bid")));
        bid(cskBidder, auction, 1050).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("₹1,100.")));
        bid(cskBidder, auction, 1450).andExpect(status().isCreated());
        bid(rcbBidder, auction, 1550).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("₹1,500 left")));
        bid(rcbBidder, 999, 1000).andExpect(status().isNotFound());
    }

    @Test
    void biddersWithoutATeamCannotBid() throws Exception {
        post(null, "/api/user/register", credentials("teamless", PASSWORD));
        long auction = start(createPlayer("Virat", 1000));
        bid(login("teamless"), auction, 1000).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("need a team")));
    }

    @Test
    void theLeadingBidCountsAgainstTheBudgetWhileTheAuctionIsLive() throws Exception {
        long rcb = createTeam("RCB", 1500);
        long other = createPlayer("Faf", 600);
        long auction = start(createPlayer("Virat", 1000));
        bid(bidderFor(rcb), auction, 1000).andExpect(status().isCreated());

        post(organizer, "/api/organizer/assign-player/" + rcb + "/" + other, null).andExpect(status().isConflict());
        put(admin, "/api/team/" + rcb, "{\"name\":\"RCB\",\"maximumBudget\":999}").andExpect(status().isConflict());

        post(organizer, "/api/auction/" + auction + "/cancel", null).andExpect(status().isOk());
        post(organizer, "/api/organizer/assign-player/" + rcb + "/" + other, null).andExpect(status().isCreated());
    }

    @Test
    void theLeadingBidTakesAPlaceInTheSquad() throws Exception {
        long rcb = createTeam("RCB", 5000);
        String bidder = bidderFor(rcb);
        long second = createOverseasPlayer("Faf", 100);
        long auction = start(createOverseasPlayer("Maxwell", 1000));
        bid(bidder, auction, 1000).andExpect(status().isCreated());
        post(organizer, "/api/organizer/assign-player/" + rcb + "/" + second, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("overseas")));

        post(organizer, "/api/auction/" + auction + "/close", null).andExpect(status().isOk());
        bid(bidder, start(second), 100).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("overseas")));
    }

    @Test
    void onlyOneAuctionRunsAtATime() throws Exception {
        long first = createPlayer("Virat", 1000);
        long second = createPlayer("Faf", 1000);
        start(first);
        post(organizer, "/api/auction", "{\"playerId\":" + second + "}").andExpect(status().isConflict());
    }

    @Test
    void thePlayerBeingAuctionedCannotBeAssignedOrDeleted() throws Exception {
        long team = createTeam("RCB", 5000);
        long player = createPlayer("Virat", 1000);
        start(player);
        post(organizer, "/api/organizer/assign-player/" + team + "/" + player, null).andExpect(status().isConflict());
        delete(admin, "/api/player/" + player).andExpect(status().isConflict());
    }

    @Test
    void cancelledAndBidlessAuctionsLeaveThePlayerUnsold() throws Exception {
        long player = createPlayer("Virat", 1000);
        String bidder = bidderFor(createTeam("RCB", 5000));

        long cancelled = start(player);
        bid(bidder, cancelled, 1000).andExpect(status().isCreated());
        post(organizer, "/api/auction/" + cancelled + "/cancel", null)
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        post(organizer, "/api/auction/" + cancelled + "/close", null).andExpect(status().isConflict());

        long bidless = start(player);
        post(organizer, "/api/auction/" + bidless + "/close", null).andExpect(jsonPath("$.status").value("UNSOLD"));

        get(bidder, "/api/player/" + player).andExpect(jsonPath("$.sold").value(false));
    }

    @Test
    void timeRunningOutSellsThePlayer() throws Exception {
        String bidder = bidderFor(createTeam("RCB", 5000));
        long player = createPlayer("Virat", 1000);
        long auction = start(player);
        bid(bidder, auction, 1000).andExpect(status().isCreated());

        auctionService.closeExpired();
        get(bidder, "/api/auction/current").andExpect(jsonPath("$.auction.status").value("LIVE"));

        setEndsAt(auction, Instant.now().minusSeconds(1));
        bid(bidderFor(createTeam("CSK", 5000)), auction, 2000).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Bidding has closed."));
        auctionService.closeExpired();

        get(bidder, "/api/auction/current").andExpect(jsonPath("$.auction.status").value("SOLD"));
        get(bidder, "/api/player/" + player).andExpect(jsonPath("$.teamName").value("RCB"));
    }

    @Test
    void aLateBidExtendsTheAuction() throws Exception {
        long auction = start(createPlayer("Virat", 1000));
        Instant almostOver = Instant.now().plusSeconds(3);
        setEndsAt(auction, almostOver);

        bid(bidderFor(createTeam("RCB", 5000)), auction, 1000).andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("select ends_at from auction where id = ?", Timestamp.class, auction).toInstant())
                .isAfter(almostOver.plusSeconds(8));
    }

    @Test
    void whenTwoTeamsBidTheSameAmountAtOnceOnlyOneWins() throws Exception {
        String rcb = bidderFor(createTeam("RCB", 5000));
        String csk = bidderFor(createTeam("CSK", 5000));
        long auction = start(createPlayer("Virat", 1000));

        List<Integer> statuses = TeamAndPlayerTests.runTogether(List.of(
                () -> bid(rcb, auction, 1000).andReturn().getResponse().getStatus(),
                () -> bid(csk, auction, 1000).andReturn().getResponse().getStatus()));

        assertThat(statuses).containsExactlyInAnyOrder(201, 409);
    }

    @Test
    void theStreamNeedsALogin() throws Exception {
        get(null, "/api/auction/stream").andExpect(status().isUnauthorized());
    }

    @Test
    @Timeout(value = 20, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void connectedBrowsersSeeBidsAsTheyHappen() throws Exception {
        String bidder = bidderFor(createTeam("RCB", 5000));
        long player = createPlayer("Virat", 1000);
        try (BufferedReader stream = openStream(bidder)) {
            assertThat(nextUpdate(stream)).contains("\"auction\":null");
            long auction = start(player);
            assertThat(nextUpdate(stream)).contains("\"status\":\"LIVE\"");
            bid(bidder, auction, 1000);
            assertThat(nextUpdate(stream)).contains("\"highestTeamName\":\"RCB\"");
            post(organizer, "/api/auction/" + auction + "/close", null);
            assertThat(nextUpdate(stream)).contains("\"status\":\"SOLD\"");
        }
    }

    /** They then fetch the teams and players again; otherwise bidders see an old budget. */
    @Test
    @Timeout(value = 20, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void connectedBrowsersHearAboutChangesToSquadsAndPlayers() throws Exception {
        long rcb = createTeam("RCB", 5000);
        long player = createPlayer("Virat", 1000);
        try (BufferedReader stream = openStream(bidderFor(rcb))) {
            nextUpdate(stream);
            post(organizer, "/api/organizer/assign-player/" + rcb + "/" + player, null).andExpect(status().isCreated());
            nextUpdate(stream);
            put(organizer, "/api/organizer/release-player/" + player, null).andExpect(status().isOk());
            nextUpdate(stream);
            put(admin, "/api/player/" + player, player("Virat", 32, "Batsman", 1500)).andExpect(status().isOk());
            nextUpdate(stream);
            long faf = createPlayer("Faf", 1000);
            nextUpdate(stream);
            delete(admin, "/api/player/" + faf).andExpect(status().isNoContent());
            nextUpdate(stream);
            long csk = createTeam("CSK", 5000);
            nextUpdate(stream);
            delete(admin, "/api/team/" + csk).andExpect(status().isNoContent());
            nextUpdate(stream);
        }
    }

    private BufferedReader openStream(String token) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auction/stream"))
                .header("Authorization", "Bearer " + token)
                .build();
        HttpResponse<InputStream> response =
                HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofInputStream());
        assertThat(response.statusCode()).isEqualTo(200);
        return new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8));
    }

    private static String nextUpdate(BufferedReader stream) throws Exception {
        String line;
        do {
            line = stream.readLine();
        } while (!line.startsWith("data:"));
        return line;
    }

    private long start(long player) throws Exception {
        return id(post(organizer, "/api/auction", "{\"playerId\":" + player + "}").andExpect(status().isCreated()));
    }

    private ResultActions bid(String token, long auction, int amount) throws Exception {
        return post(token, "/api/auction/" + auction + "/bids", "{\"amount\":" + amount + "}");
    }

    private void setEndsAt(long auction, Instant time) {
        jdbc.update("update auction set ends_at = ? where id = ?", Timestamp.from(time), auction);
    }
}
