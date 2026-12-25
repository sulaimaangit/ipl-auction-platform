package com.examly.springapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.DefaultApplicationArguments;

import com.examly.springapp.configuration.FirstAdminCreator;
import com.examly.springapp.entity.Role;
import com.examly.springapp.service.LoginAttempts;
import com.jayway.jsonpath.JsonPath;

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
                .andExpect(status().isOk());
        post(null, "/api/user/login", credentials("virat", PASSWORD)).andExpect(status().isUnauthorized());
        post(null, "/api/user/login", credentials("virat", "New@12345")).andExpect(status().isOk());
    }

    @Test
    void aNewPasswordEndsAllOtherLogins() throws Exception {
        post(null, "/api/user/register", credentials("virat", PASSWORD));
        String here = login("virat");
        String elsewhere = login("virat");

        String renewed = JsonPath.read(body(put(here, "/api/user/me/password",
                "{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"New@12345\"}")), "$.token");

        get(elsewhere, "/api/user/me").andExpect(status().isUnauthorized());
        get(here, "/api/user/me").andExpect(status().isUnauthorized());
        get(renewed, "/api/user/me").andExpect(status().isOk());
    }

    @Test
    void adminsResetForgottenPasswords() throws Exception {
        String url = "/api/user/" + id(post(null, "/api/user/register", credentials("virat", PASSWORD))) + "/password";
        String token = login("virat");
        String newPassword = "{\"newPassword\":\"New@12345\"}";

        put(organizer, url, newPassword).andExpect(status().isForbidden());
        put(admin, url, "{\"newPassword\":\"weak\"}").andExpect(status().isBadRequest());
        get(token, "/api/user/me").andExpect(status().isOk());

        put(admin, url, newPassword).andExpect(status().isNoContent());
        get(token, "/api/user/me").andExpect(status().isUnauthorized());
        post(null, "/api/user/login", credentials("virat", "New@12345")).andExpect(status().isOk());

        // Otherwise a borrowed admin tab could take over the account without knowing the password.
        put(admin, "/api/user/" + id(get(admin, "/api/user/me")) + "/password", newPassword)
                .andExpect(status().isConflict());
    }

    @Test
    void disabledAccountsCannotBeUsedUntilTheyAreEnabledAgain() throws Exception {
        String url = "/api/user/" + id(post(null, "/api/user/register", credentials("virat", PASSWORD))) + "/active";
        String token = login("virat");

        put(organizer, url, "{\"active\":false}").andExpect(status().isForbidden());
        put(admin, url, "{\"active\":false}").andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        get(token, "/api/user/me").andExpect(status().isUnauthorized());
        post(null, "/api/user/login", credentials("virat", PASSWORD)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(containsString("disabled")));
        // Someone who does not know the password learns nothing.
        post(null, "/api/user/login", credentials("virat", "Wrong@1234")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid username or password."));

        put(admin, url, "{\"active\":true}").andExpect(status().isOk());
        login("virat");
    }

    @Test
    void usersCanBeDeletedUnlessTheyHavePlacedBids() throws Exception {
        String url = "/api/user/" + id(post(null, "/api/user/register", credentials("virat", PASSWORD)));
        String token = login("virat");
        delete(organizer, url).andExpect(status().isForbidden());
        delete(admin, url).andExpect(status().isNoContent());
        get(token, "/api/user/me").andExpect(status().isUnauthorized());

        String bidder = bidderFor(createTeam("RCB", 5000));
        long auction = id(post(organizer, "/api/auction", "{\"playerId\":" + createPlayer("Virat", 1000) + "}"));
        post(bidder, "/api/auction/" + auction + "/bids", "{\"amount\":1000}").andExpect(status().isCreated());
        delete(admin, "/api/user/" + id(get(bidder, "/api/user/me"))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("Disable the account instead")));
    }

    @Test
    void adminsCannotLockThemselvesOut() throws Exception {
        String self = "/api/user/" + id(get(admin, "/api/user/me"));
        put(admin, self + "/active", "{\"active\":false}").andExpect(status().isConflict());
        delete(admin, self).andExpect(status().isConflict());

        // A disabled admin does not count as another admin.
        String other = "/api/user/" + id(get(tokenForNew(Role.ADMIN), "/api/user/me"));
        put(admin, other + "/active", "{\"active\":false}").andExpect(status().isOk());
        put(admin, self + "/access", "{\"role\":\"BIDDER\"}").andExpect(status().isConflict());
        put(admin, other + "/active", "{\"active\":true}").andExpect(status().isOk());
        put(admin, self + "/access", "{\"role\":\"BIDDER\"}").andExpect(status().isOk());
    }

    @Test
    void guessingAPasswordIsSlowedDown() throws Exception {
        post(null, "/api/user/register", credentials("guessed", PASSWORD));
        String token = login("guessed");
        for (int i = 0; i < 5; i++) {
            post(null, "/api/user/login", credentials("guessed", "Wrong@1234")).andExpect(status().isUnauthorized());
        }
        post(null, "/api/user/login", credentials("GUESSED", PASSWORD)).andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail").value(containsString("Wait a minute")));
        get(token, "/api/user/me").andExpect(status().isOk());
    }

    @Test
    void failedLoginsAreForgottenAfterAWhile() {
        LoginAttempts attempts = new LoginAttempts(1, Duration.ZERO);
        attempts.begin("virat");
        assertThatCode(() -> attempts.begin("virat")).doesNotThrowAnyException();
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
