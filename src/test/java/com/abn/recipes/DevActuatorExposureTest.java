package com.abn.recipes;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class DevActuatorExposureTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void showsHealthDetailsAndKeepsSensitiveEndpointsOff() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").exists());

        mockMvc.perform(get("/actuator/metrics"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/actuator/loggers"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/actuator/mappings"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/actuator/heapdump"))
                .andExpect(status().isNotFound());
    }
}
