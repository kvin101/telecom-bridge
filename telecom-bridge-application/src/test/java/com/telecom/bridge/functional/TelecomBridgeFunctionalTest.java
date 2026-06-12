package com.telecom.bridge.functional;

import com.telecom.bridge.simulator.DiameterSimulatorServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class TelecomBridgeFunctionalTest {

    private static final int SIMULATOR_PORT;
    private static final DiameterSimulatorServer SIMULATOR;

    static {
        try {
            SIMULATOR_PORT = findFreePort();
            SIMULATOR = new DiameterSimulatorServer(SIMULATOR_PORT, 50);
            SIMULATOR.start();
            Thread.sleep(300);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @Autowired
    private WebTestClient webTestClient;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("diameter.host", () -> "localhost");
        registry.add("diameter.port", () -> SIMULATOR_PORT);
    }

    @AfterAll
    static void stopSimulator() {
        SIMULATOR.close();
    }

    @Test
    void chargeEndToEnd() throws InterruptedException {
        Thread.sleep(2000);

        webTestClient.post()
                .uri("/api/v1/charge")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "msisdn": "918589034213",
                          "requestedUnits": 100,
                          "serviceContextId": "voice@local"
                        }
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.resultCode").isEqualTo(2001)
                .jsonPath("$.msisdn").isEqualTo("918589034213");
    }

    private static int findFreePort() throws Exception {
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
