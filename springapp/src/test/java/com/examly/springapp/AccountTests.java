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
    void usersEditTheirOwnDetailsAndStayLoggedIn() throws Exception {
        long id = id(post(null, "/api/user/register", credentials("virat", PASSWORD)));
        String token = login("virat");

        put(token, "/api/user/me", "{\"username\":\"king\",\"fullName\":\" Virat K \",\"email\":\"v@example.com\",\"phone\":\"\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.fullName").value("Virat K"))
                .andExpect(jsonPath("$.phone").isEmpty())
                .andExpect(jsonPath("$.role").value("BIDDER"));

        get(token, "/api/user/me").andExpect(jsonPath("$.username").value("king"));
        login("king");
    }

    @Test
    void anOldTokenNeverOpensTheAccountOfWhoeverTakesTheOldUsername() throws Exception {
        long renamed = id(post(null, "/api/user/register", credentials("virat", PASSWORD)));
        String token = login("virat");
        put(token, "/api/user/me", "{\"username\":\"king\"}").andExpect(status().isOk());
        post(null, "/api/user/register", credentials("virat", PASSWORD)).andExpect(status().isCreated());

        get(token, "/api/user/me").andExpect(jsonPath("$.id").value(renamed));
    }

    @Test
    void aUsernameSomeoneElseHasIsRefusedButYourOwnMayChangeCase() throws Exception {
        post(null, "/api/user/register", credentials("virat", PASSWORD));
        post(null, "/api/user/register", credentials("rohit", PASSWORD));
        String token = login("virat");

        put(token, "/api/user/me", "{\"username\":\"ROHIT\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("That username is taken."));
        put(token, "/api/user/me", "{\"username\":\"Virat\"}").andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"a b,x@example.com,", "virat,not-an-email,", "virat,x@example.com,call me"})
    void badDetailsAreRejected(String username, String email, String phone) throws Exception {
        put(admin, "/api/user/me", "{\"username\":\"" + username + "\",\"email\":\"" + email + "\",\"phone\":\""
                + (phone == null ? "" : phone) + "\"}").andExpect(status().isBadRequest());
    }

    @Test
    void onlyAdminsEditOtherPeoplesDetails() throws Exception {
        long id = id(post(null, "/api/user/register", credentials("virat", PASSWORD)));
        String details = "{\"username\":\"virat\",\"fullName\":\"Virat K\"}";

        put(null, "/api/user/me", details).andExpect(status().isUnauthorized());
        put(login("virat"), "/api/user/" + id + "/profile", details).andExpect(status().isForbidden());
        put(organizer, "/api/user/" + id + "/profile", details).andExpect(status().isForbidden());
        put(admin, "/api/user/" + id + "/profile", details).andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Virat K"));
    }

    @Test
    void changingThePasswordNeedsTheCurrentOneAndAStrongNewOne() throws Exception {
        post(null, "/api/user/register", credentials("virat", PASSWORD));
        String token = login("virat");
        String url = "/api/user/me/password";

        put(token, url, "{\"currentPassword\":\"Wrong@1234\",\"newPassword\":\"New@12345\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Your current password is not correct."));
        put(token, url, "{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"weak\"}")
                .andExpect(status().isBadRequest());
        login("virat");

        put(token, url, "{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"New@12345\"}")
                .andExpect(status().isNoContent());
        post(null, "/api/user/login", credentials("virat", PASSWORD)).andExpect(status().isUnauthorized());
        post(null, "/api/user/login", credentials("virat", "New@12345")).andExpect(status().isOk());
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
