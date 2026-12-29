package duorun;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.TitleScreen;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/** Liaison directe entre les deux jeux (port 25566) : salle d'attente, lancement, décompte. */
final class Lobby {
    static final int PORT = 25566;
    static volatile String peerName;              // pseudo de l'autre joueur
    static volatile String settings = "";         // réglages reçus de l'hôte
    static volatile String status = "";
    private static volatile ServerSocket server;
    private static volatile Socket socket;
    private static volatile PrintWriter out;

    static void host() {
        if (server != null) return;
        close();
        try {
            ServerSocket listening = new ServerSocket(PORT);
            server = listening;
            thread(() -> {
                try {
                    while (true) talk(listening.accept(), null);
                } catch (IOException e) {
                    // salle fermée
                }
            });
        } catch (IOException e) {
            status = "Port " + PORT + " occupé";
        }
    }

    static void join(String ip) {
        close();
        status = "Connexion...";
        thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(ip, PORT), 5000);
                talk(s, ip);
            } catch (IOException e) {
                status = "Salle introuvable (IP, Radmin ou pare-feu ?)";
            }
        });
    }

    /** Lit les messages jusqu'à la déconnexion. hostIp vaut null côté hôte. */
    private static void talk(Socket s, String hostIp) {
        try {
            socket = s;
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
            send("HELLO " + MinecraftClient.getInstance().getSession().getUsername());
            String line;
            while ((line = in.readLine()) != null) {
                String[] parts = line.split(" ", 2);
                String value = parts.length > 1 ? parts[1] : "";
                if (parts[0].equals("HELLO")) {
                    peerName = value;
                    status = "";
                } else if (hostIp != null) {
                    handleAsGuest(parts[0], value, hostIp);
                }
            }
        } catch (IOException e) {
            // connexion perdue
        }
        if (socket == s) {
            peerName = null;
            out = null;
            status = "Déconnecté";
        }
    }

    private static void handleAsGuest(String command, String value, String hostIp) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (command.equals("SETTINGS")) {
            settings = value;
        } else if (command.equals("JOIN")) {
            client.execute(() -> client.openScreen(new ConnectScreen(new TitleScreen(), client, hostIp, 25565)));
        } else if (command.equals("COUNT")) {
            String[] data = value.split(";", 2);
            client.execute(() -> client.openScreen(new CountdownScreen(data[0], data[1])));
        }
    }

    static void send(String line) {
        PrintWriter writer = out;
        if (writer != null) writer.println(line);
    }

    static void close() {
        try {
            if (socket != null) socket.close();
            if (server != null) server.close();
        } catch (IOException ignored) {
        }
        socket = null;
        server = null;
        out = null;
        peerName = null;
        settings = "";
        status = "";
    }

    private static void thread(Runnable task) {
        Thread t = new Thread(task, "DuoRun-salle");
        t.setDaemon(true);
        t.start();
    }
}
