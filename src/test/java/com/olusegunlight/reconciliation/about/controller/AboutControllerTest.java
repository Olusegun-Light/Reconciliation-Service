package com.olusegunlight.reconciliation.about.controller;

import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureMockMvc
class AboutControllerTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void reportsTheNameAndVersionFromTheBuild() {
        MvcTestResult result = mvc.get().uri("/api/v1/about").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("reconciliation-service");
        assertThat(result).bodyJson().extractingPath("$.version").isEqualTo("0.0.1-SNAPSHOT");
        assertThat(result).bodyJson().extractingPath("$.builtAt").isNotNull();
        assertThat(result).bodyJson().extractingPath("$.javaVersion").asString().startsWith("25");
    }
}
