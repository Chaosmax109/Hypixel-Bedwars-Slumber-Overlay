package de.slumberoverlay;

import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.function.Supplier;

/** Kleiner Webserver fuer die OBS-Browserquelle; nur von diesem PC aus erreichbar. */
public class OverlayServer {
    private final Supplier<String> data, history;
    private final File soundDir;
    private final byte[] page, alertPage, historyPage;
    private final ServerSocket socket;

    public OverlayServer(Supplier<String> data, Supplier<String> history, File soundDir, int port) throws IOException {
        this.data = data;
        this.history = history;
        this.soundDir = soundDir;
        this.page = readPage("/slumberoverlay.html");
        this.alertPage = readPage("/slumberalerts.html");
        this.historyPage = readPage("/slumberhistory.html");
        this.socket = new ServerSocket(port, 20, InetAddress.getByName("127.0.0.1"));
        Thread t = new Thread(new Runnable() {
            @Override public void run() { loop(); }
        }, "SlumberOverlay-HTTP");
        t.setDaemon(true);
        t.start();
    }

    public int getPort() { return socket.getLocalPort(); }

    private void loop() {
        while (!socket.isClosed()) {
            try (Socket client = socket.accept()) {
                client.setSoTimeout(1000);
                handle(client);
            } catch (IOException ignored) {
                // Abgebrochene Verbindung: naechste Anfrage bedienen
            }
        }
    }

    private void handle(Socket client) throws IOException {
        BufferedReader in = new BufferedReader(
                new InputStreamReader(client.getInputStream(), StandardCharsets.US_ASCII));
        String request = in.readLine();
        if (request == null) return;
        String header;
        while ((header = in.readLine()) != null && !header.isEmpty()) { /* Header ueberspringen */ }

        String[] parts = request.split(" ");
        String path = parts.length > 1 ? parts[1].split("\\?")[0] : "";
        if (path.equals("/")) {
            send(client, "200 OK", "text/html", page);
        } else if (path.equals("/alerts")) {
            send(client, "200 OK", "text/html", alertPage);
        } else if (path.equals("/history")) {
            send(client, "200 OK", "text/html", historyPage);
        } else if (path.equals("/history/data")) {
            send(client, "200 OK", "application/json", history.get().getBytes(StandardCharsets.UTF_8));
        } else if (path.equals("/data")) {
            send(client, "200 OK", "application/json", data.get().getBytes(StandardCharsets.UTF_8));
        } else if (path.equals("/sound/session") || path.equals("/sound/total")) {
            sendSound(client, path.endsWith("session") ? "session" : "gesamt");
        } else {
            send(client, "404 Not Found", "text/plain", new byte[0]);
        }
    }

    /** Eigener Ton, z. B. session.mp3 oder gesamt.ogg im Sound-Ordner. */
    private void sendSound(Socket client, String name) throws IOException {
        for (String[] type : new String[][]{{"mp3", "audio/mpeg"}, {"ogg", "audio/ogg"}, {"wav", "audio/wav"}}) {
            File file = new File(soundDir, name + "." + type[0]);
            if (file.isFile()) {
                send(client, "200 OK", type[1], Files.readAllBytes(file.toPath()));
                return;
            }
        }
        send(client, "404 Not Found", "text/plain", new byte[0]);
    }

    private static void send(Socket client, String status, String type, byte[] body) throws IOException {
        OutputStream out = client.getOutputStream();
        out.write(("HTTP/1.1 " + status + "\r\nContent-Type: " + type + "; charset=utf-8\r\nContent-Length: "
                + body.length + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n")
                .getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    private static byte[] readPage(String name) throws IOException {
        try (InputStream in = OverlayServer.class.getResourceAsStream(name)) {
            if (in == null) throw new FileNotFoundException(name + " fehlt in der Mod");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }
}
