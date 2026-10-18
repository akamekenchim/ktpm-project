// src/test/.../controller/UserAccountControllerTest.java
package com.bluemoon.bluemoon_backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;


import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserAccountControllerTest {

    @Autowired MockMvc mockMvc;

    String json(String username, String role) {
        return """
            {"username": "%s", "password": "secret123", "role": "%s"}
            """.formatted(username, role);
    }

    @Test
    void register_returns201_andHidesPassword() throws Exception {
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("TST-ctl1", "ADMIN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").isNumber())
                .andExpect(jsonPath("$.username").value("TST-ctl1"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void register_invalidBody_returns400() throws Exception {
        // username rỗng + role sai → @Valid chặn, service không hề được gọi
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("", "BOSS")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getById_returns200() throws Exception {
        String body = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("TST-ctl2", "ADMIN")))
                .andReturn().getResponse().getContentAsString();
        // lấy userId từ JSON vừa trả về (cách thô, đủ dùng cho test)
        String id = body.replaceAll(".*\"userId\":(\\d+).*", "$1");

        mockMvc.perform(get("/api/users/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("TST-ctl2"));
    }
    @Test
    void register_duplicateUsername_returns409() throws Exception {
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(json("TST-ctl3", "ADMIN")));
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(json("TST-ctl3", "ADMIN")))
               .andExpect(status().isConflict())
               .andExpect(jsonPath("$.status").value(409))
               .andExpect(jsonPath("$.message").isNotEmpty());
    }
    
    @Test
    void getById_missing_returns404() throws Exception {
        mockMvc.perform(get("/api/users/-1"))
               .andExpect(status().isNotFound())
               .andExpect(jsonPath("$.status").value(404));
    }
    
    @Test
    void register_invalidBody_returnsFieldErrors() throws Exception {
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(json("", "BOSS")))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.fieldErrors.username").exists())
               .andExpect(jsonPath("$.fieldErrors.role").exists());
    }
    
    @Test
    void changePassword_returns204_thenWrongOldReturns409() throws Exception {
        String body = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("TST-ctl-cp", "ADMIN")))
                .andReturn().getResponse().getContentAsString();
        String id = body.replaceAll(".*\"userId\":(\\d+).*", "$1");

        mockMvc.perform(put("/api/users/" + id + "/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"oldPassword": "secret123", "newPassword": "newpass456"}
                            """))
                .andExpect(status().isNoContent());

        // mật khẩu đã đổi → dùng lại "secret123" làm mật khẩu cũ phải bị từ chối
        mockMvc.perform(put("/api/users/" + id + "/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"oldPassword": "secret123", "newPassword": "another789"}
                            """))
                .andExpect(status().isConflict());
    }
    @Test
    void patchAccount_returns200_withUpdatedFields() throws Exception {
        String body = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("TST-ctl-up", "ADMIN")))
                .andReturn().getResponse().getContentAsString();
        String id = body.replaceAll(".*\"userId\":(\\d+).*", "$1");

        mockMvc.perform(patch("/api/users/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"phoneNumber": "0922222222"}
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("0922222222"))
                .andExpect(jsonPath("$.username").value("TST-ctl-up"));
    }
}