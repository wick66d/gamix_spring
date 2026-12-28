package com.wick66d.gamix_spring.store;

import com.wick66d.gamix_spring.identity.config.SecurityConfig;
import com.wick66d.gamix_spring.identity.services.UserService;
import com.wick66d.gamix_spring.store.platform.CreatePlatformDTO;
import com.wick66d.gamix_spring.store.platform.PlatformController;
import com.wick66d.gamix_spring.store.platform.PlatformDTO;
import com.wick66d.gamix_spring.store.platform.PlatformService;
import com.wick66d.gamix_spring.store.region.RegionController;
import com.wick66d.gamix_spring.store.region.RegionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({PlatformController.class, RegionController.class})
@Import(SecurityConfig.class)
class CatalogControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlatformService platformService;

    @MockitoBean
    private RegionService regionService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void createPlatformReadsTheJsonBody() throws Exception {
        when(platformService.createPlatform(new CreatePlatformDTO(1L, "PC"))).thenReturn(new PlatformDTO(5L, 1L, "Elden Ring", "PC"));

        mockMvc.perform(post("/platforms/create-platform")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": 1, "name": "PC"}""")
                        .with(adminJwt()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void deleteTakesTheIdFromThePath() throws Exception {
        mockMvc.perform(delete("/platforms/delete-platform/{id}", 5).with(adminJwt()).with(csrf())).andExpect(status().isNoContent());
        mockMvc.perform(delete("/regions/delete-region/{id}", 7).with(adminJwt()).with(csrf())).andExpect(status().isNoContent());

        verify(platformService).deletePlatform(5L);
        verify(regionService).deleteRegion(7L);
    }

    private static RequestPostProcessor adminJwt() {
        return jwt()
                .jwt(builder -> builder.subject(UUID.randomUUID().toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }
}
