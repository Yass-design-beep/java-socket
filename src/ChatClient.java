import java.io.*;
import java.net.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Client de Chat - Mini Projet Java Socket
 * Cas 3 : Le client peut communiquer avec le serveur et les autres clients
 * 
 * Le client :
 * - Se connecte au serveur via TCP
 * - Envoie des messages (diffusés à tous par le serveur)
 * - Reçoit les messages du serveur et des autres clients
 * - Affiche une interface graphique conviviale
 */
public class ChatClient extends JFrame {

    // ======================== COMPOSANTS RÉSEAU ========================
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private boolean connected = false;

    // ======================== COMPOSANTS GUI ========================
    // Panel de connexion
    private JPanel loginPanel;
    private JTextField usernameField;
    private JTextField serverField;
    private JTextField portField;
    private JButton connectButton;

    // Panel de chat
    private JPanel chatPanel;
    private JTextArea chatArea;
    private JTextField messageField;
    private JButton sendButton;
    private JButton disconnectButton;
    private JLabel connectionLabel;

    // ======================== CONSTRUCTEUR ========================
    public ChatClient() {
        initGUI();
    }

    /**
     * Initialise l'interface graphique du client
     */
    private void initGUI() {
        setTitle("💬 Chat Client");
        setSize(650, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // ============ PANEL DE CONNEXION ============
        loginPanel = new JPanel(new GridBagLayout());
        loginPanel.setBackground(new Color(45, 45, 55));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Titre
        JLabel loginTitle = new JLabel("Connexion au Chat", SwingConstants.CENTER);
        loginTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        loginTitle.setForeground(new Color(100, 200, 255));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        loginPanel.add(loginTitle, gbc);

        // Nom d'utilisateur
        JLabel userLabel = new JLabel("Nom d'utilisateur :");
        userLabel.setForeground(new Color(200, 200, 220));
        userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1;
        loginPanel.add(userLabel, gbc);

        usernameField = createStyledTextField("MonPseudo");
        gbc.gridx = 1; gbc.gridy = 1;
        loginPanel.add(usernameField, gbc);

        // Adresse du serveur
        JLabel serverLabel = new JLabel("Adresse serveur :");
        serverLabel.setForeground(new Color(200, 200, 220));
        serverLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        gbc.gridx = 0; gbc.gridy = 2;
        loginPanel.add(serverLabel, gbc);

        serverField = createStyledTextField("localhost");
        gbc.gridx = 1; gbc.gridy = 2;
        loginPanel.add(serverField, gbc);

        // Port
        JLabel portLabel = new JLabel("Port :");
        portLabel.setForeground(new Color(200, 200, 220));
        portLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        gbc.gridx = 0; gbc.gridy = 3;
        loginPanel.add(portLabel, gbc);

        portField = createStyledTextField("12345");
        gbc.gridx = 1; gbc.gridy = 3;
        loginPanel.add(portField, gbc);

        // Bouton de connexion
        connectButton = new JButton("Se connecter");
        connectButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        connectButton.setBackground(new Color(50, 180, 100));
        connectButton.setForeground(Color.WHITE);
        connectButton.setFocusPainted(false);
        connectButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        connectButton.setPreferredSize(new Dimension(200, 40));
        connectButton.addActionListener(e -> connectToServer());
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        loginPanel.add(connectButton, gbc);

        // ============ PANEL DE CHAT ============
        chatPanel = new JPanel(new BorderLayout(5, 5));
        chatPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        chatPanel.setBackground(new Color(45, 45, 55));

        // Header du chat
        JPanel chatHeader = new JPanel(new BorderLayout());
        chatHeader.setBackground(new Color(30, 30, 40));
        chatHeader.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));

        connectionLabel = new JLabel("Connecté");
        connectionLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        connectionLabel.setForeground(new Color(100, 255, 100));

        disconnectButton = new JButton("Déconnexion");
        disconnectButton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        disconnectButton.setBackground(new Color(220, 80, 80));
        disconnectButton.setForeground(Color.WHITE);
        disconnectButton.setFocusPainted(false);
        disconnectButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        disconnectButton.addActionListener(e -> disconnect());

        chatHeader.add(connectionLabel, BorderLayout.WEST);
        chatHeader.add(disconnectButton, BorderLayout.EAST);

        // Zone de chat
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        chatArea.setBackground(new Color(35, 35, 45));
        chatArea.setForeground(new Color(220, 220, 220));
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setMargin(new Insets(10, 10, 10, 10));
        JScrollPane chatScroll = new JScrollPane(chatArea);

        // Zone d'envoi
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

        chatPanel.add(chatHeader, BorderLayout.NORTH);
        chatPanel.add(chatScroll, BorderLayout.CENTER);
        chatPanel.add(inputPanel, BorderLayout.SOUTH);

        // ---- Afficher le panel de connexion par défaut ----
        setContentPane(loginPanel);

        // ---- Fermeture propre ----
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnect();
            }
        });
    }

    /**
     * Crée un champ de texte stylisé
     */
    private JTextField createStyledTextField(String placeholder) {
        JTextField field = new JTextField(15);
        field.setText(placeholder);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBackground(new Color(55, 55, 70));
        field.setForeground(Color.WHITE);
        field.setCaretColor(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 90)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        return field;
    }

    // ======================== LOGIQUE RÉSEAU ========================

    /**
     * Se connecte au serveur avec les paramètres saisis
     */
    private void connectToServer() {
        String username = usernameField.getText().trim();
        String server = serverField.getText().trim();
        int port;

        // Validation des champs
        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Veuillez entrer un nom d'utilisateur.",
                    "Erreur", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Le port doit être un nombre valide.",
                    "Erreur", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Connexion dans un thread séparé
        new Thread(() -> {
            try {
                socket = new Socket(server, port);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                connected = true;

                // Envoyer le nom d'utilisateur au serveur
                out.println(username);

                // Basculer vers le panel de chat
                SwingUtilities.invokeLater(() -> {
                    setTitle("💬 Chat - " + username);
                    connectionLabel.setText("✅ Connecté en tant que " + username + " (" + server + ":" + port + ")");
                    setContentPane(chatPanel);
                    revalidate();
                    repaint();
                    messageField.requestFocus();
                });

                // Lire le message de bienvenue et les messages suivants
                String message;
                while ((message = in.readLine()) != null) {
                    appendMessage(message);
                }
            } catch (ConnectException e) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this,
                            "Impossible de se connecter au serveur.\nVérifiez que le serveur est démarré.",
                            "Erreur de connexion", JOptionPane.ERROR_MESSAGE);
                });
            } catch (IOException e) {
                if (connected) {
                    appendMessage("[SYSTÈME] Connexion perdue avec le serveur.");
                }
            } finally {
                connected = false;
                SwingUtilities.invokeLater(() -> {
                    connectionLabel.setText("❌ Déconnecté");
                    connectionLabel.setForeground(new Color(255, 100, 100));
                });
            }
        }).start();
    }

    /**
     * Envoie un message au serveur
     */
    private void sendMessage() {
        String message = messageField.getText().trim();
        if (!message.isEmpty() && connected) {
            out.println(message);
            appendMessage("Moi : " + message);
            messageField.setText("");
        }
    }

    /**
     * Déconnecte le client du serveur
     */
    private void disconnect() {
        connected = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            // Ignorer
        }
        SwingUtilities.invokeLater(() -> {
            setTitle("💬 Chat Client");
            setContentPane(loginPanel);
            revalidate();
            repaint();
        });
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

    // ======================== POINT D'ENTRÉE ========================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ChatClient client = new ChatClient();
            client.setVisible(true);
        });
    }
}