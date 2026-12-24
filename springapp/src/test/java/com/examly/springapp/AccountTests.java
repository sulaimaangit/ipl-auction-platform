package com.examly.springapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.DefaultApplicationArguments;

import com.examly.springapp.configuration.FirstAdminCreator;
import com.examly.springapp.entity.Role;

class AccountTests extends ApiTest {

    @Test
    void newAccountsAreBiddersEvenWhenTheyAskToBeAdmin() throws Exception {
        post(null, "/api/user/register",
                "{\"username\":\"sneaky\",\"password\":\"" + PASSWORD + "\",\"role\":\"ADMIN\",\"userId\":1}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("BIDDER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void passwordsAreStoredHashed() throws Exception {
        post(null, "/api/user/register", credentials("virat", PASSWORD)).andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("select password from users where username = 'virat'", String.class))
                .startsWith("{bcrypt}")
                .doesNotContain(PASSWORD);
    }

    @Test
    void usernamesAreUniqueIgnoringCase() throws Exception {
        post(null, "/api/user/register", credentials("Virat", PASSWORD)).andExpect(status().isCreated());
        post(null, "/api/user/register", credentials("virat", PASSWORD)).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @CsvSource({"short,Aa@1", "nodigit,Password@", "noupper,password@1", "nospecial,Password1", "a,Test@1234"})
    void weakPasswordsAndBadUsernamesAreRejected(String username, String password) throws Exception {
        post(null, "/api/user/register", credentials(username, password)).andExpect(status().isBadRequest());
    }

    @Test
    void passwordsLongerThanBcryptAllowsAreRejected() throws Exception {
        post(null, "/api/user/register", credentials("longpass", "Aa@1" + "é".repeat(60)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginChecksThePassword() throws Exception {
        post(null, "/api/user/register", credentials("virat", PASSWORD));

        String wrongPassword = body(post(null, "/api/user/login", credentials("virat", "Wrong@1234"))
                .andExpect(status().isUnauthorized()));
        String unknownUser = body(post(null, "/api/user/login", credentials("nobody", PASSWORD))
                .andExpect(status().isUnauthorized()));
        assertThat(wrongPassword).isEqualTo(unknownUser);

        post(null, "/api/user/login", credentials("virat", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.username").value("virat"));
    }

    @Test
    void onlyAdminsSeeUsersAndNobodySeesPasswords() throws Exception {
        get(null, "/api/user").andExpect(status().isUnauthorized());
        get(organizer, "/api/user").andExpect(status().isForbidden());
        get(admin, "/api/user").andExpect(status().isOk()).andExpect(content().string(not(containsString("bcrypt"))));
    }

    @Test
    void forgedTokensAreRejected() throws Exception {
        get(admin.substring(0, admin.lastIndexOf('.')) + ".AAAA", "/api/team").andExpect(status().isUnauthorized());
        // {"alg":"none"} with {"sub":"admin"} and no signature
        get("eyJhbGciOiJub25lIn0.eyJzdWIiOiJhZG1pbiJ9.", "/api/team").andExpect(status().isUnauthorized());
    }

    @Test
    void roleChangesApplyToTokensAlreadyIssued() throws Exception {
        String otherAdmin = tokenForNew(Role.ADMIN);
        long id = id(get(otherAdmin, "/api/user/me"));

        put(admin, "/api/user/" + id + "/access", "{\"role\":\"BIDDER\"}").andExpect(status().isOk());

        get(otherAdmin, "/api/user").andExpect(status().isForbidden());
    }

    @Test
    void theLastAdminCannotBeDemoted() throws Exception {
        long id = id(get(admin, "/api/user/me"));
        put(admin, "/api/user/" + id + "/access", "{\"role\":\"BIDDER\"}").andExpect(status().isConflict());
    }

    @ParameterizedTest
    @CsvSource({"POST,/api/team", "POST,/api/player", "DELETE,/api/team/1", "DELETE,/api/player/1"})
    void onlyAdminsManageTeamsAndPlayers(String method, String url) throws Exception {
        if (method.equals("POST")) {
            post(null, url, "{}").andExpect(status().isUnauthorized());
            post(organizer, url, "{}").andExpect(status().isForbidden());
        } else {
            delete(null, url).andExpect(status().isUnauthorized());
            delete(organizer, url).andExpect(status().isForbidden());
        }
    }

    @Test
    void biddersCannotRunTheAuctionAndStaffCannotBid() throws Exception {
        String bidder = bidderFor(createTeam("RCB", 1000));
        post(bidder, "/api/organizer/assign-player/1/1", null).andExpect(status().isForbidden());
        post(bidder, "/api/auction", "{\"playerId\":1}").andExpect(status().isForbidden());
        post(bidder, "/api/auction/1/close", null).andExpect(status().isForbidden());
        post(organizer, "/api/auction/1/bids", "{\"amount\":100}").andExpect(status().isForbidden());
    }

    @Test
    void theFirstAdminIsCreatedOnlyWhenThereIsNone() throws Exception {
        var creator = new FirstAdminCreator(userRepo, passwordEncoder, "boss", PASSWORD);
        creator.run(new DefaultApplicationArguments());
        assertThat(userRepo.existsByUsernameIgnoreCase("boss")).isFalse();

        jdbc.update("delete from users");
        creator.run(new DefaultApplicationArguments());
        get(login("boss"), "/api/user").andExpect(status().isOk());
    }
}
