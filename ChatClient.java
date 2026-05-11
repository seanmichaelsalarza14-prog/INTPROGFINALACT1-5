import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;

public class ChatClient extends JFrame {

    private JTextArea chatArea;
    private JTextField messageField;
    private JButton sendButton;
    private JComboBox<String> userDropdown;
    private JLabel statusLabel;
    private JLabel serverInfoLabel;

    private Socket socket;
    private BufferedReader input;
    private PrintWriter output;

    private String username;

    private final String SERVER_IP = "172.18.40.161";
    private final int SERVER_PORT = 8000;

    public ChatClient() {

        username = JOptionPane.showInputDialog(this, "Enter username:");

        if (username == null || username.trim().isEmpty()) {
            username = "Anonymous" + System.currentTimeMillis();
        }

        setTitle("Chat Client - " + username);
        setSize(500, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Chat area
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);

        // Message field
        messageField = new JTextField();

        // Send button
        sendButton = new JButton("Send");

        // User dropdown
        userDropdown = new JComboBox<>();
        userDropdown.addItem("All");

        // Status labels
        statusLabel = new JLabel("Status: Disconnected");
        serverInfoLabel = new JLabel(
            "Server: " + SERVER_IP + " | Port: " + SERVER_PORT
        );

        // Top panel
        JPanel topPanel = new JPanel(new GridLayout(2, 1));
        topPanel.add(statusLabel);
        topPanel.add(serverInfoLabel);

        // Bottom panel
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(userDropdown, BorderLayout.WEST);
        bottomPanel.add(messageField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);

        // Add components
        add(topPanel, BorderLayout.NORTH);
        add(new JScrollPane(chatArea), BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        // Button actions
        sendButton.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());

        // Connect to server
        connectToServer();

        setVisible(true);
    }

    private void connectToServer() {

        try {

            socket = new Socket(SERVER_IP, SERVER_PORT);

            input = new BufferedReader(
                new InputStreamReader(socket.getInputStream())
            );

            output = new PrintWriter(socket.getOutputStream(), true);

            // Send username to server
            output.println(username);

            statusLabel.setText("Status: Connected");
            chatArea.append("Connected to server.\n");

            // Receive messages thread
            Thread receiveThread = new Thread(() -> {

                try {

                    String message;

                    while ((message = input.readLine()) != null) {

                        if (message.startsWith("USERLIST:")) {

                            updateUserDropdown(message);

                        } else {

                            chatArea.append(message + "\n");

                            // Auto scroll to latest message
                            chatArea.setCaretPosition(
                                chatArea.getDocument().getLength()
                            );
                        }
                    }

                } catch (IOException e) {

                    statusLabel.setText("Status: Disconnected");
                    chatArea.append("Disconnected from server.\n");
                }
            });

            receiveThread.start();

        } catch (IOException e) {

            statusLabel.setText("Status: Disconnected");

            JOptionPane.showMessageDialog(
                this,
                "Cannot connect to server."
            );
        }
    }

    private void updateUserDropdown(String message) {

        SwingUtilities.invokeLater(() -> {

            userDropdown.removeAllItems();
            userDropdown.addItem("All");

            String users = message.substring(9);

            if (!users.isEmpty()) {

                String[] userList = users.split(",");

                for (String user : userList) {

                    if (!user.equals(username)) {
                        userDropdown.addItem(user);
                    }
                }
            }
        });
    }

    private void sendMessage() {

        String message = messageField.getText().trim();

        if (message.isEmpty()) {
            return;
        }

        String selectedUser =
            (String) userDropdown.getSelectedItem();

        if (selectedUser == null || selectedUser.equals("All")) {

            // Public message
            output.println(message);

        } else {

            // Private message
            output.println(
                "PRIVATE:" + selectedUser + ":" + message
            );
        }

        // Clear message field
        messageField.setText("");
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(ChatClient::new);
    }
}