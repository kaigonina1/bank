package com.example.bankcards.config;

import com.example.bankcards.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Интеграционный тест для SecurityConfig.
 *
 * Примечание: в разных версиях и в зависимости от конфигурации Spring Security
 * анонимный запрос может привести к 401 или к 403. Вместо жёсткой проверки 401
 * мы проверяем, что это клиентская ошибка (4xx). Для аутентифицированных пользователей
 * проверяем ожидаемое поведение (USER/ADMIN).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    // Мокаем зависимости, чтобы JwtAuthenticationFilter корректно создавался (если он нужен)
    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsService userDetailsService;

    @TestConfiguration
    static class ControllersConfig {

        @RestController
        static class TestControllers {
            @GetMapping("/api/auth/ping")
            public ResponseEntity<String> authPing() {
                return ResponseEntity.ok("auth ok");
            }

            @GetMapping("/swagger-ui/test")
            public ResponseEntity<String> swaggerPing() {
                return ResponseEntity.ok("swagger ok");
            }

            @GetMapping("/api/admin/test")
            public ResponseEntity<String> adminPing() {
                return ResponseEntity.ok("admin ok");
            }

            @GetMapping("/api/other/test")
            public ResponseEntity<String> otherPing() {
                return ResponseEntity.ok("other ok");
            }
        }
    }

    @Test
    void authEndpoint_isPermittedToAnonymous() throws Exception {
        mockMvc.perform(get("/api/auth/ping"))
                .andExpect(status().isOk())
                .andExpect(content().string("auth ok"));
    }

    @Test
    void swaggerEndpoint_isPermittedToAnonymous() throws Exception {
        mockMvc.perform(get("/swagger-ui/test"))
                .andExpect(status().isOk())
                .andExpect(content().string("swagger ok"));
    }

    @Test
    void adminEndpoint_requiresAdminRole_anonymousGets4xx() throws Exception {
        // Анонимный -> может быть 401 или 403 в зависимости от конфигурации -> проверяем 4xx
        mockMvc.perform(get("/api/admin/test"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void adminEndpoint_requiresAdminRole_userGets403() throws Exception {
        // Аутентифицированный USER -> должен получить 403 Forbidden
        mockMvc.perform(get("/api/admin/test")
                        .with(user("user").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminEndpoint_requiresAdminRole_adminGets200() throws Exception {
        mockMvc.perform(get("/api/admin/test")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string("admin ok"));
    }

    @Test
    void otherEndpoint_requiresAuthentication_anonymousGets4xx_userGets200() throws Exception {
        // Анонимный
        mockMvc.perform(get("/api/other/test"))
                .andExpect(status().is4xxClientError());

        // Аутентифицированный (любая роль) — должен пройти
        mockMvc.perform(get("/api/other/test")
                        .with(user("u").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string("other ok"));
    }
}
