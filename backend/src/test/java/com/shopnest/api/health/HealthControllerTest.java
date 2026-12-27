package com.shopnest.api.health;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.shopnest.api.security.JwtAuthenticationFilter;
import com.shopnest.api.security.SecurityConfiguration;
import com.shopnest.api.security.TokenService;
import io.jsonwebtoken.impl.DefaultClaims;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
@Import({SecurityConfiguration.class, JwtAuthenticationFilter.class})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TokenService tokenService;

    @MockBean
    private JdbcTemplate jdbcTemplate;

    @Test
    void healthEndpointReportsApplicationStatus() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.application").value("SHOPNEST"));
    }

    @Test
    void customerTokenIsForbiddenFromAdminRoutes() throws Exception {
        when(tokenService.parse("customer-token"))
                .thenReturn(new DefaultClaims(Map.of("uid", 1L, "roles", List.of("CUSTOMER"))));
        doReturn(List.of("ACTIVE")).when(jdbcTemplate)
                .queryForList(eq("SELECT status FROM users WHERE id = ?"), eq(String.class), eq(1L));

        mockMvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer customer-token"))
                .andExpect(status().isForbidden());
    }
}
