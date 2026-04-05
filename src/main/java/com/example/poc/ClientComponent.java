package com.example.poc;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

@Component
@Profile("client")
public class ClientComponent implements CommandLineRunner {

    @Value("${SERVER_HOST:localhost}")
    private String serverHost;

    private final Random random = new Random();
    private final int numThreads = ThreadLocalRandom.current().nextInt(2, 5);
    private final ExecutorService clientExecutor = Executors.newFixedThreadPool(numThreads);

    @Override
    public void run(String... args) throws Exception {
        for (int i = 0; i < numThreads; i++) {
            clientExecutor.submit(this::startClient);
        }
    }

    private void startClient() {
        while (!Thread.currentThread().isInterrupted()) {
            try (Socket socket = new Socket()) {
                bindToLocalPort(socket);

                int targetPort = random.nextInt(11) + 10050;
                socket.connect(new InetSocketAddress(serverHost, targetPort));
                System.out.printf("Client bound to local port %d, connected to %s:%d%n",
                        socket.getLocalPort(), serverHost, targetPort);

                try (OutputStream outputStream = socket.getOutputStream()) {
                    while (socket.isConnected() && !socket.isClosed()) {
                        String heartbeat = "heartbeat";
                        outputStream.write(heartbeat.getBytes());
                        outputStream.flush();
                        Thread.sleep(3000);
                    }
                }

            } catch (IOException e) {
                System.err.println("Client error: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("Client interrupted.");
            }

            // Wait a bit before trying to reconnect
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void bindToLocalPort(Socket socket) throws IOException {
        int retries = 10; // Avoid infinite loops
        for (int i = 0; i < retries; i++) {
            int localPort = random.nextInt(11) + 20050;
            try {
                socket.bind(new InetSocketAddress(localPort));
                return; // Success
            } catch (BindException e) {
                System.err.printf("Local port %d already in use. Retrying...%n", localPort);
            }
        }
        throw new IOException("Could not find an available local port after " + retries + " retries.");
    }
}
