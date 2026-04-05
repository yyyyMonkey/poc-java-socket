package com.example.poc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Instant;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
@Profile("server")
@EnableScheduling
public class ServerComponent implements CommandLineRunner {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Set<Socket> activeClients = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final ExecutorService serverExecutor = Executors.newFixedThreadPool(11);
    private final ExecutorService clientExecutor = Executors.newCachedThreadPool();

    @Override
    public void run(String... args) throws Exception {
        for (int port = 10050; port <= 10060; port++) {
            final int p = port;
            serverExecutor.submit(() -> startServer(p));
        }
    }

    private void startServer(int port) {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            logJsonEvent("SERVER_STARTED", serverSocket.getInetAddress().getHostAddress(), null, 0, "Server started on port " + port);
            while (!Thread.currentThread().isInterrupted()) {
                Socket clientSocket = serverSocket.accept();
                activeClients.add(clientSocket);
                clientExecutor.submit(() -> handleClient(clientSocket));
            }
        } catch (IOException e) {
            logJsonEvent("SERVER_ERROR", "localhost", null, 0, "Error on port " + port + ": " + e.getMessage());
        }
    }

    private void handleClient(Socket clientSocket) {
        try (InputStream inputStream = clientSocket.getInputStream()) {
            String clientIp = clientSocket.getInetAddress().getHostAddress();
            int clientPort = clientSocket.getPort();
            logJsonEvent("CLIENT_CONNECTED", "localhost", clientIp, clientPort, "Client connected");

            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                // For this example, we just discard the data.
                // In a real application, you would process it.
            }

        } catch (IOException e) {
            logJsonEvent("CLIENT_ERROR", "localhost", clientSocket.getInetAddress().getHostAddress(), clientSocket.getPort(), "Client error: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                // Ignore
            }
            activeClients.remove(clientSocket);
            logJsonEvent("CLIENT_DISCONNECTED", "localhost", clientSocket.getInetAddress().getHostAddress(), clientSocket.getPort(), "Client disconnected");
        }
    }

    @Scheduled(fixedRate = 5000)
    public void logStatusReport() {
        logJsonEvent("STATUS_REPORT", "localhost", null, 0, "Active connections: " + activeClients.size());
        for (Socket socket : activeClients) {
            logJsonEvent("CLIENT_STATUS", "localhost", socket.getInetAddress().getHostAddress(), socket.getPort(), "Client connection active");
        }
    }

    private void logJsonEvent(String eventType, String serverIp, String clientIp, int clientSourcePort, String message) {
        try {
            ObjectNode json = objectMapper.createObjectNode();
            json.put("event_type", eventType);
            json.put("server_ip", serverIp);
            if (clientIp != null) {
                json.put("client_ip", clientIp);
                json.put("client_source_port", clientSourcePort);
            }
            json.put("message", message);
            json.put("timestamp", Instant.now().toString());
            System.out.println(objectMapper.writeValueAsString(json));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}