package com.skillbridge.socket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Optional Java Lab 10 Extension: TCP Socket-based Peer Study Room Chat Server & Client.
 */
public final class CampusChatExtension {

    private CampusChatExtension() { }

    public static class CampusChatServer {
        private static final int DEFAULT_PORT = 5050;
        private final Set<PrintWriter> connectedClients = ConcurrentHashMap.newKeySet();
        private final ExecutorService clientPool = Executors.newCachedThreadPool();

        public void start(int port) throws IOException {
            System.out.println("SkillBridge Peer Chat Server listening on port " + port + "...");
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                while (!serverSocket.isClosed()) {
                    Socket clientSocket = serverSocket.accept();
                    clientPool.submit(() -> handleClient(clientSocket));
                }
            } finally {
                clientPool.shutdownNow();
            }
        }

        private void handleClient(Socket socket) {
            PrintWriter out = null;
            try (Socket autoClose = socket;
                 BufferedReader in = new BufferedReader(new InputStreamReader(autoClose.getInputStream()))) {
                out = new PrintWriter(autoClose.getOutputStream(), true);
                connectedClients.add(out);
                out.println("Connected to SkillBridge TCP Peer Study Chat. Type 'bye' to exit.");
                String line;
                while ((line = in.readLine()) != null) {
                    if ("bye".equalsIgnoreCase(line.trim())) {
                        out.println("bye");
                        break;
                    }
                    for (PrintWriter client : connectedClients) {
                        if (client != out) client.println(line);
                    }
                }
            } catch (IOException ex) {
                System.err.println("Client connection closed: " + ex.getMessage());
            } finally {
                if (out != null) {
                    connectedClients.remove(out);
                    out.close();
                }
            }
        }

        public static void main(String[] args) throws IOException {
            int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
            new CampusChatServer().start(port);
        }
    }

    public static class CampusChatClient {
        public static void main(String[] args) throws IOException {
            String host = args.length > 0 ? args[0] : "localhost";
            int port = args.length > 1 ? Integer.parseInt(args[1]) : 5050;
            String studentName = args.length > 2 ? args[2] : "Student";
            try (Socket socket = new Socket(host, port);
                 BufferedReader serverIn = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter serverOut = new PrintWriter(socket.getOutputStream(), true);
                 BufferedReader consoleIn = new BufferedReader(new InputStreamReader(System.in))) {
                Thread listener = new Thread(() -> {
                    try {
                        String msg;
                        while ((msg = serverIn.readLine()) != null) {
                            System.out.println(msg);
                            if ("bye".equalsIgnoreCase(msg.trim())) break;
                        }
                    } catch (IOException ignored) { }
                }, "chat-listener");
                listener.setDaemon(true);
                listener.start();
                String typed;
                while ((typed = consoleIn.readLine()) != null) {
                    if ("bye".equalsIgnoreCase(typed.trim())) { serverOut.println("bye"); break; }
                    serverOut.println("[" + studentName + "]: " + typed);
                }
            }
        }
    }
}
