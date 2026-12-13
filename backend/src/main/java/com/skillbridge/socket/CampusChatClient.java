package com.skillbridge.socket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Optional Java Lab 10 Extension: TCP Socket Chat Client connecting to CampusChatServer.
 */
public class CampusChatClient {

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
                        if ("bye".equalsIgnoreCase(msg.trim())) {
                            break;
                        }
                    }
                } catch (IOException ignored) {
                    // Socket closed
                }
            }, "chat-listener");
            listener.setDaemon(true);
            listener.start();

            String typed;
            while ((typed = consoleIn.readLine()) != null) {
                if ("bye".equalsIgnoreCase(typed.trim())) {
                    serverOut.println("bye");
                    break;
                }
                serverOut.println("[" + studentName + "]: " + typed);
            }
        }
    }
}
