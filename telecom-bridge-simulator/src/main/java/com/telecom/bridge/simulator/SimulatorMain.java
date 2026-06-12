package com.telecom.bridge.simulator;

public final class SimulatorMain {

    private SimulatorMain() {
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("DIAMETER_PORT", "3868"));
        long delayMs = Long.parseLong(System.getenv().getOrDefault("DIAMETER_DELAY_MS", "75"));

        DiameterSimulatorServer server = new DiameterSimulatorServer(port, delayMs);
        server.start();

        Runtime.getRuntime().addShutdownHook(new Thread(server::close));
        Thread.currentThread().join();
    }
}
