package com.example.taskmanager;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Map;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TaskmanagerApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    String alice, bob, aliceToken, bobToken;
    final String password = "local-test-password-only";

    String register(String username) throws Exception {
        var data = Map.of("username", username, "email", username+"@example.test", "password", password);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.password").doesNotExist())
            .andExpect(jsonPath("$.ownedTasks").doesNotExist());
        var response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("username",username,"password",password))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }

    @BeforeEach void users() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0,8);
        alice = "alice_"+suffix; bob = "bob_"+suffix;
        aliceToken = register(alice); bobToken = register(bob);
    }

    String bearer(String token) { return "Bearer "+token; }
    String body() throws Exception {
        return json.writeValueAsString(Map.of("title","Review report","description","Test task","priority","HIGH","status","PENDING"));
    }
    long create() throws Exception {
        String response = mvc.perform(post("/api/tasks").header("Authorization",bearer(aliceToken))
            .contentType(MediaType.APPLICATION_JSON).content(body()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.ownerUsername").value(alice))
            .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }

    @Test void noAuthenticationAndMalformedTokenAreRejected() throws Exception {
        mvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/tasks").header("Authorization","Bearer malformed")).andExpect(status().isUnauthorized());
    }

    @Test void unrelatedUserCannotReadEditOrDelete() throws Exception {
        long id=create();
        mvc.perform(get("/api/tasks").header("Authorization",bearer(bobToken))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/tasks/"+id).header("Authorization",bearer(bobToken))).andExpect(status().isNotFound());
        mvc.perform(put("/api/tasks/"+id).header("Authorization",bearer(bobToken)).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isNotFound());
        mvc.perform(delete("/api/tasks/"+id).header("Authorization",bearer(bobToken))).andExpect(status().isNotFound());
    }

    @Test void collaboratorReadsButCannotEdit() throws Exception {
        long id=create();
        mvc.perform(put("/api/tasks/"+id+"/collaborators/"+bob).header("Authorization",bearer(aliceToken))).andExpect(status().isOk());
        mvc.perform(get("/api/tasks/"+id).header("Authorization",bearer(bobToken))).andExpect(status().isOk());
        mvc.perform(put("/api/tasks/"+id).header("Authorization",bearer(bobToken)).contentType(MediaType.APPLICATION_JSON).content(body())).andExpect(status().isNotFound());
        mvc.perform(delete("/api/tasks/"+id).header("Authorization",bearer(bobToken))).andExpect(status().isNotFound());
    }

    @Test void ownerCanDeleteAndPayloadCannotAssignOwner() throws Exception {
        long id=create();
        mvc.perform(delete("/api/tasks/"+id).header("Authorization",bearer(aliceToken))).andExpect(status().isNoContent());
        mvc.perform(post("/api/tasks").header("Authorization",bearer(aliceToken)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"Injected\",\"status\":\"PENDING\",\"priority\":\"LOW\",\"owner\":{\"username\":\"other\"}}"))
            .andExpect(status().isBadRequest());
    }

    @Test void invalidFieldsAndRoleInjectionFail() throws Exception {
        mvc.perform(post("/api/tasks").header("Authorization",bearer(aliceToken)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"title\":\"\",\"priority\":\"HIGH\",\"status\":\"PENDING\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"roleuser\",\"email\":\"role@example.test\",\"password\":\"local-test-password-only\",\"role\":\"ROLE_ADMIN\"}"))
            .andExpect(status().isBadRequest());
    }
}
