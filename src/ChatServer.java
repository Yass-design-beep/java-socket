import java.io.*;
import java.net.*;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;

/**
 * Serveur de Chat - Mini Projet Java Socket
 * Cas 3 : Les clients communiquent entre eux ET avec le serveur
 * 
 * Le serveur :
 * - Accepte les connexions de plusieurs clients
 * - Diffuse les messages entre tous les clients
 * - Peut envoyer ses propres messages aux clients
 * - Affiche une interface graphique pour suivre les conversations
 */
public class ChatServer extends JFrame {

    // ======================== COMPOSANTS RÉSEAU ========================
    private ServerSocket serverSocket;
    private final int PORT = 12345;
    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private boolean running = false;

    // ======================== COMPOSANTS GUI ========================
    private JTextArea chatArea;
    private JTextField messageField;
    private JButton sendButton;
    private JButton startButton;
    private JLabel statusLabel;
    private JList<String> clientList;
    private DefaultListModel<String> clientListModel;

    // ======================== CONSTRUCTEUR ========================
    public ChatServer() {
        initGUI();
    }

    /**
     * Initialise l'interface graphique du serveur
     */
    private void initGUI() {
        setTitle("🖥️ Serveur de Chat");
        setSize(750, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // ---- Panel principal ----
        JPanel mainPanel = new JPanel(new BorderLayout(5, 5));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainPanel.setBackground(new Color(45, 45, 55));

        // ---- Header ----
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(30, 30, 40));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));

        JLabel titleLabel = new JLabel("Serveur de Chat");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(new Color(100, 200, 255));

        statusLabel = new JLabel("⏹ Arrêté");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        statusLabel.setForeground(new Color(255, 100, 100));

        startButton = new JButton("Démarrer");
        startButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        startButton.setBackground(new Color(50, 180, 100));
        startButton.setForeground(Color.WHITE);
        startButton.setFocusPainted(false);
        startButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        startButton.addActionListener(e -> toggleServer());

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(statusLabel, BorderLayout.CENTER);
        headerPanel.add(startButton, BorderLayout.EAST);

        // ---- Zone de chat ----
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        chatArea.setBackground(new Color(35, 35, 45));
        chatArea.setForeground(new Color(220, 220, 220));
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setMargin(new Insets(10, 10, 10, 10));
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 90)), 
                " Messages ", 0, 0, 
                new Font("Segoe UI", Font.BOLD, 12), new Color(150, 150, 180)));

        // ---- Liste des clients connectés ----
        clientListModel = new DefaultListModel<>();
        clientList = new JList<>(clientListModel);
        clientList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        clientList.setBackground(new Color(35, 35, 45));
        clientList.setForeground(new Color(200, 200, 220));
        JScrollPane clientScroll = new JScrollPane(clientList);
        clientScroll.setPreferredSize(new Dimension(160, 0));
        clientScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 90)), 
                " Clients connectés ", 0, 0, 
                new Font("Segoe UI", Font.BOLD, 12), new Color(150, 150, 180)));

        // ---- Panel central (chat + liste clients) ----
        JPanel centerPanel = new JPanel(new BorderLayout(5, 0));
        centerPanel.setBackground(new Color(45, 45, 55));
        centerPanel.add(chatScroll, BorderLayout.CENTER);
        centerPanel.add(clientScroll, BorderLayout.EAST);

        // ---- Panel d'envoi de message ----
        JPanel inputPanel = new JPanel(new BorderLayout(5, 0));
        inputPanel.setBackground(new Color(45, 45, 55));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));

        messageField = new JTextField();
        messageField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        messageField.setBackground(new Color(55, 55, 70));
        messageField.setForeground(Color.WHITE);
        messageField.setCaretColor(Color.WHITE);
        messageField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 90)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        messageField.addActionListener(e -> sendMessage());

        sendButton = new JButton("Envoyer");
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        sendButton.setBackground(new Color(80, 130, 220));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFocusPainted(false);
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        sendButton.addActionListener(e -> sendMessage());

        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        // ---- Assemblage ----
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        mainPanel.add(inputPanel, BorderLayout.SOUTH);

        add(mainPanel);

        // ---- Fermeture propre ----
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopServer();
            }
        });
    }

    // ======================== LOGIQUE SERVEUR ========================

    /**
     * Démarre ou arrête le serveur
     */
    private void toggleServer() {
        if (!running) {
            startServer();
        } else {
            stopServer();
        }
    }

    /**
     * Démarre le serveur sur le port défini
     */
    private void startServer() {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(PORT);
                running = true;
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("▶ En écoute sur le port " + PORT);
                    statusLabel.setForeground(new Color(100, 255, 100));
                    startButton.setText("Arrêter");
                    startButton.setBackground(new Color(220, 80, 80));
                });
                appendMessage("[SERVEUR] Serveur démarré sur le port " + PORT);

                // Boucle d'acceptation des clients
                while (running) {
                    try {
                        Socket clientSocket = serverSocket.accept();
                        ClientHandler handler = new ClientHandler(clientSocket);
                        clients.add(handler);
                        new Thread(handler).start();
                    } catch (SocketException e) {
                        if (running) appendMessage("[ERREUR] " + e.getMessage());
                    }
                }
            } catch (IOException e) {
                appendMessage("[ERREUR] Impossible de démarrer le serveur : " + e.getMessage());
            }
        }).start();
    }

    /**
     * Arrête le serveur et déconnecte tous les clients
     */
    private void stopServer() {
        running = false;
        try {
            // Déconnecter tous les clients
            for (ClientHandler client : clients) {
                client.disconnect();
            }
            clients.clear();
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            SwingUtilities.invokeLater(() -> {
                statusLabel.setText("⏹ Arrêté");
                statusLabel.setForeground(new Color(255, 100, 100));
                startButton.setText("Démarrer");
                startButton.setBackground(new Color(50, 180, 100));
                clientListModel.clear();
            });
            appendMessage("[SERVEUR] Serveur arrêté.");
        } catch (IOException e) {
            appendMessage("[ERREUR] " + e.getMessage());
        }
    }

    /**
     * Envoie un message du serveur à tous les clients
     */
    private void sendMessage() {
        String message = messageField.getText().trim();
        if (!message.isEmpty() && running) {
            String fullMessage = "[SERVEUR] : " + message;
            appendMessage(fullMessage);
            broadcast(fullMessage, null);
            messageField.setText("");
        }
    }

    /**
     * Diffuse un message à tous les clients connectés
     * @param message Le message à diffuser
     * @param sender Le client émetteur (null si c'est le serveur)
     */
    private void broadcast(String message, ClientHandler sender) {
        for (ClientHandler client : clients) {
            if (client != sender) {
                client.sendMessage(message);
            }
        }
    }

    /**
     * Affiche un message dans la zone de chat (thread-safe)
     */
    private void appendMessage(String message) {
        String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
        SwingUtilities.invokeLater(() -> {
            chatArea.append("[" + timestamp + "] " + message + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    /**
     * Met à jour la liste des clients connectés dans la GUI
     */
    private void updateClientList() {
        SwingUtilities.invokeLater(() -> {
            clientListModel.clear();
            for (ClientHandler client : clients) {
                clientListModel.addElement(client.getUsername());
            }
        });
    }

    // ======================== GESTIONNAIRE DE CLIENT ========================

    /**
     * Classe interne qui gère la communication avec un client individuel.
     * Chaque client connecté a son propre thread ClientHandler.
     */
    private class ClientHandler implements Runnable {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;
        private String username;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                // Initialiser les flux d'entrée/sortie
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                // Lire le nom d'utilisateur envoyé par le client
                username = in.readLine();
                if (username == null || username.trim().isEmpty()) {
                    username = "Anonyme_" + socket.getPort();
                }

                appendMessage(username + " s'est connecté.");
                broadcast(username + " a rejoint le chat.", this);
                updateClientList();

                // Envoyer la confirmation au client
                out.println("Bienvenue " + username + " ! Vous êtes connecté au serveur.");

                // Boucle de réception des messages du client
                String message;
                while ((message = in.readLine()) != null) {
                    String fullMessage = username + " : " + message;
                    appendMessage(fullMessage);
                    broadcast(fullMessage, this); // Diffuser aux autres clients
                }
            } catch (IOException e) {
                // Le client s'est déconnecté
            } finally {
                disconnect();
                clients.remove(this);
                appendMessage(username + " s'est déconnecté.");
                broadcast(username + " a quitté le chat.", this);
                updateClientList();
            }
        }

        /**
         * Envoie un message au client
         */
        public void sendMessage(String message) {
            if (out != null) {
                out.println(message);
            }
        }

        /**
         * Déconnecte le client proprement
         */
        public void disconnect() {
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException e) {
                // Ignorer
            }
        }

        public String getUsername() {
            return username;
        }
    }

    // ======================== POINT D'ENTRÉE ========================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ChatServer server = new ChatServer();
            server.setVisible(true);
        });
    }
}