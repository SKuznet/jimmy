package org.example.routing;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RoutingController.class)
class RoutingControllerTest {
    @MockitoBean
    RouteService routeService;

    @org.springframework.beans.factory.annotation.Autowired
    MockMvc mvc;

    @Test
    void routing_ok() throws Exception {
        given(routeService.route("CZE", "ITA")).willReturn(java.util.List.of("CZE", "AUT", "ITA"));

        mvc.perform(get("/routing/CZE/ITA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.route[0]").value("CZE"))
                .andExpect(jsonPath("$.route[1]").value("AUT"))
                .andExpect(jsonPath("$.route[2]").value("ITA"));
    }

    @Test
    void routing_badRequest_onServiceError() throws Exception {
        willThrow(new IllegalArgumentException("No route")).given(routeService).route("AAA", "BBB");

        mvc.perform(get("/routing/AAA/BBB"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void routing_badRequest_onInvalidFormat() throws Exception {
        // origin code is invalid (2 letters), so the controller path matches but service rejects
        willThrow(new IllegalArgumentException("cca3 must be 3 letters")).given(routeService).route("AA", "ITA");

        mvc.perform(get("/routing/AA/ITA"))
                .andExpect(status().isBadRequest());
    }
}

