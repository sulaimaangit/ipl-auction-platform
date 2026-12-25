package com.examly.springapp;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.examly.springapp.entity.Role;
import com.examly.springapp.entity.User;
import com.examly.springapp.repository.UserRepo;
import com.jayway.jsonpath.JsonPath;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/** Starts the whole application against its own temporary PostgreSQL, emptied before each test. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "spring.config.import=",
        "app.admin.username=",
        "app.admin.password=",
        "app.jwt.secret=",
        "app.auction.min-increment=100",
        "app.squad.max-players=3",
        "app.squad.max-overseas=1",
        // Tests close expired auctions themselves.
        "app.auction.close-check-interval=1h",
})
@AutoConfigureMockMvc
abstract class ApiTest {

    static final String PASSWORD = "Test@1234";

    private static final EmbeddedPostgres POSTGRES = startPostgres();

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    UserRepo userRepo;
    @Autowired
    PasswordEncoder passwordEncoder;

    String admin;
    String organizer;

    private static EmbeddedPostgres startPostgres() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void useEmbeddedPostgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
    }

    @BeforeEach
    void resetDatabase() throws Exception {
        // The auction first, as the live stream reads it first too: otherwise the two can block each other.
        jdbc.execute("truncate auction, bid, squad_change, player, users, team restart identity");
        admin = tokenForNew(Role.ADMIN);
        organizer = tokenForNew(Role.ORGANIZER);
    }

    String tokenForNew(Role role) throws Exception {
        String username = role.name().toLowerCase() + "-" + UUID.randomUUID().toString().substring(0, 8);
        userRepo.save(new User(username, passwordEncoder.encode(PASSWORD), role));
        return login(username);
    }

    /** Registers through the API and has an admin assign the team, as in real use. */
    String bidderFor(long teamId) throws Exception {
        String username = "bidder-" + UUID.randomUUID().toString().substring(0, 8);
        long id = id(post(null, "/api/user/register", credentials(username, PASSWORD)));
        put(admin, "/api/user/" + id + "/access", "{\"role\":\"BIDDER\",\"teamId\":" + teamId + "}");
        return login(username);
    }

    String login(String username) throws Exception {
        return JsonPath.read(body(post(null, "/api/user/login", credentials(username, PASSWORD))), "$.token");
    }

    static String credentials(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    long createTeam(String name, int budget) throws Exception {
        return id(post(admin, "/api/team", "{\"name\":\"" + name + "\",\"maximumBudget\":" + budget + "}"));
    }

    long createPlayer(String name, int price) throws Exception {
        return id(post(admin, "/api/player", player(name, 32, "Batsman", price)));
    }

    long createOverseasPlayer(String name, int price) throws Exception {
        return id(post(admin, "/api/player", player(name, 32, "Bowler", price).replace("}", ",\"overseas\":true}")));
    }

    static String player(String name, int age, String category, int price) {
        return "{\"name\":\"" + name + "\",\"age\":" + age + ",\"category\":\"" + category
                + "\",\"biddingPrice\":" + price + "}";
    }

    ResultActions get(String token, String url) throws Exception {
        return send(HttpMethod.GET, token, url, null);
    }

    ResultActions post(String token, String url, String json) throws Exception {
        return send(HttpMethod.POST, token, url, json);
    }

    ResultActions put(String token, String url, String json) throws Exception {
        return send(HttpMethod.PUT, token, url, json);
    }

    ResultActions delete(String token, String url) throws Exception {
        return send(HttpMethod.DELETE, token, url, null);
    }

    private ResultActions send(HttpMethod method, String token, String url, String json) throws Exception {
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.request(method, url);
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(body(result), "$.id")).longValue();
    }
}
