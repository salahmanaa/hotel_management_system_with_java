import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.math.BigDecimal;
import java.util.Random;
import java.util.Collections;
import java.util.ArrayList;

public class HotelManagementGUI extends JFrame {
    
    // Couleurs professionnelles
    private static final Color PRIMARY_COLOR = new Color(26, 35, 126);
    private static final Color SECONDARY_COLOR = new Color(63, 81, 181);
    private static final Color ACCENT_COLOR = new Color(255, 193, 7);
    private static final Color SUCCESS_COLOR = new Color(46, 125, 50);
    private static final Color WARNING_COLOR = new Color(245, 124, 0);
    private static final Color ERROR_COLOR = new Color(198, 40, 40);
    private static final Color INFO_COLOR = new Color(2, 136, 209);
    private static final Color BACKGROUND_COLOR = new Color(250, 250, 252);
    private static final Color CARD_COLOR = Color.WHITE;
    private static final Color TEXT_PRIMARY = new Color(33, 33, 33);
    private static final Color TEXT_SECONDARY = new Color(117, 117, 117);
    
    private Hotel hotel;
    private HotelDAO hotelDAO;
    private PaymentDAO paymentDAO;
    private List<Room> rooms;
    
    private JTable roomsTable;
    private DefaultTableModel roomsTableModel;
    private JTextArea outputArea;
    private JPanel mainPanel;
    private JLabel statsTotal, statsLibre, statsOccupe, statsRevenu;
    
    public HotelManagementGUI() {
        setTitle("🏨 Elite Hotel Management System");
        setSize(1500, 950);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        createUI();
        initializeDatabase();
        loadRoomsData();
        updateStats();
    }
    
    private void initializeDatabase() {
        try {
            DatabaseConnection.getConnection();
            hotelDAO = new HotelDAO();
            paymentDAO = new PaymentDAO();
            rooms = hotelDAO.getAllRooms();
            hotel = new Hotel(rooms);
            hotel.syncRoomsFromDB();
            appendOutput("✅ Connexion à la base de données établie\n");
            appendOutput("✅ " + rooms.size() + " chambres chargées\n");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Erreur de connexion à la base de données:\n" + e.getMessage(),
                "Erreur Critique",
                JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
    
    private void createUI() {
        mainPanel = new JPanel(new BorderLayout(0, 0));
        mainPanel.setBackground(BACKGROUND_COLOR);
        
        JPanel headerPanel = createModernHeader();
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        
        JPanel bodyPanel = new JPanel(new BorderLayout(15, 15));
        bodyPanel.setBackground(BACKGROUND_COLOR);
        bodyPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 15, 20));
        
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(900);
        splitPane.setDividerSize(2);
        splitPane.setBorder(null);
        
        JPanel leftPanel = createModernLeftPanel();
        JPanel rightPanel = createModernRightPanel();
        
        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        
        bodyPanel.add(splitPane, BorderLayout.CENTER);
        
        JPanel statsPanel = createModernStatsPanel();
        bodyPanel.add(statsPanel, BorderLayout.SOUTH);
        
        mainPanel.add(bodyPanel, BorderLayout.CENTER);
        add(mainPanel);
    }
    
    private JPanel createModernHeader() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gp = new GradientPaint(0, 0, PRIMARY_COLOR, getWidth(), 0, SECONDARY_COLOR);
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        panel.setPreferredSize(new Dimension(0, 100));
        panel.setLayout(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        
        JPanel titlePanel = new JPanel(new GridLayout(2, 1, 0, 5));
        titlePanel.setOpaque(false);
        
        JLabel titleLabel = new JLabel("🏨 ELITE HOTEL MANAGEMENT");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        titleLabel.setForeground(Color.WHITE);
        
        JLabel subtitleLabel = new JLabel("Système Professionnel de Gestion Hôtelière");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        subtitleLabel.setForeground(new Color(220, 230, 255));
        
        titlePanel.add(titleLabel);
        titlePanel.add(subtitleLabel);
        
        JLabel versionLabel = new JLabel("v2.0 Pro");
        versionLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        versionLabel.setForeground(ACCENT_COLOR);
        versionLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ACCENT_COLOR, 2, true),
            BorderFactory.createEmptyBorder(5, 15, 5, 15)
        ));
        
        panel.add(titlePanel, BorderLayout.WEST);
        panel.add(versionLabel, BorderLayout.EAST);
        
        return panel;
    }
    
    private JPanel createModernLeftPanel() {
    JPanel panel = new JPanel(new BorderLayout(0, 15));
    panel.setBackground(BACKGROUND_COLOR);
    
    JPanel tableCard = createCard();
    tableCard.setLayout(new BorderLayout(0, 10));
    
    JLabel tableTitle = new JLabel("📋 État des Chambres");
    tableTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
    tableTitle.setForeground(TEXT_PRIMARY);
    tableCard.add(tableTitle, BorderLayout.NORTH);
    
    String[] columns = {"N° Chambre", "Type", "Statut", "Prix Semaine", "Prix Weekend"};
    roomsTableModel = new DefaultTableModel(columns, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    
    roomsTable = new JTable(roomsTableModel);
    roomsTable.setRowHeight(45);  // ← PLUS GRAND (était 40)
    roomsTable.setFont(new Font("Segoe UI", Font.PLAIN, 15));  // ← PLUS GRAND
    roomsTable.setSelectionBackground(new Color(232, 245, 253));
    roomsTable.setSelectionForeground(TEXT_PRIMARY);
    roomsTable.setGridColor(new Color(240, 240, 240));
    roomsTable.setShowVerticalLines(true);
    roomsTable.setShowHorizontalLines(true);
    
    // EN-TÊTE DU TABLEAU - CORRIGÉ
    roomsTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 15));  // ← PLUS GRAND
    roomsTable.getTableHeader().setBackground(SECONDARY_COLOR);  // ← BLEU
    roomsTable.getTableHeader().setForeground(Color.WHITE);  // ← TEXTE BLANC
    roomsTable.getTableHeader().setPreferredSize(new Dimension(0, 50));  // ← PLUS HAUT (était 45)
    roomsTable.getTableHeader().setReorderingAllowed(false);  // ← Empêche de réorganiser les colonnes
    roomsTable.getTableHeader().setOpaque(false);  // ← IMPORTANT pour la couleur
    
    // Renderer pour centrer et colorer
    DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer() {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(JLabel.CENTER);
            
            if (!isSelected) {
                if (row % 2 == 0) {
                    c.setBackground(Color.WHITE);
                } else {
                    c.setBackground(new Color(248, 249, 250));
                }
            }
            
            if (column == 2 && value != null) {
                if (value.toString().contains("Libre")) {
                    setForeground(SUCCESS_COLOR);
                    setFont(getFont().deriveFont(Font.BOLD, 15f));
                } else {
                    setForeground(ERROR_COLOR);
                    setFont(getFont().deriveFont(Font.BOLD, 15f));
                }
            } else {
                setForeground(TEXT_PRIMARY);
                setFont(new Font("Segoe UI", Font.PLAIN, 15));
            }
            
            return c;
        }
    };
    
    for (int i = 0; i < roomsTable.getColumnCount(); i++) {
        roomsTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
    }
    
    // Ajuster les largeurs des colonnes
    roomsTable.getColumnModel().getColumn(0).setPreferredWidth(120);  // N° Chambre
    roomsTable.getColumnModel().getColumn(1).setPreferredWidth(100);  // Type
    roomsTable.getColumnModel().getColumn(2).setPreferredWidth(120);  // Statut
    roomsTable.getColumnModel().getColumn(3).setPreferredWidth(150);  // Prix Semaine
    roomsTable.getColumnModel().getColumn(4).setPreferredWidth(150);  // Prix Weekend
    
    JScrollPane scrollPane = new JScrollPane(roomsTable);
    scrollPane.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));
    scrollPane.getViewport().setBackground(Color.WHITE);
    
    tableCard.add(scrollPane, BorderLayout.CENTER);
    panel.add(tableCard, BorderLayout.CENTER);
    
    JPanel buttonPanel = createModernButtonPanel();
    panel.add(buttonPanel, BorderLayout.SOUTH);
    
    return panel;
}
    
    private JPanel createModernButtonPanel() {
        JPanel mainPanel = new JPanel(new GridLayout(3, 1, 0, 12));
        mainPanel.setBackground(BACKGROUND_COLOR);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 0, 0, 0));
        
        // Opérations
        JPanel opsPanel = createButtonSection("Opérations Principales");
        JPanel opsGrid = new JPanel(new GridLayout(2, 3, 10, 10));
        opsGrid.setBackground(CARD_COLOR);
        
        opsGrid.add(createStyledButton("🎬 Simulation", PRIMARY_COLOR, e -> runSimulation()));
        opsGrid.add(createStyledButton("🛏️ Réserver", SUCCESS_COLOR, e -> showReservationDialog()));
        opsGrid.add(createStyledButton("🔄 Changer", INFO_COLOR, e -> showChangeRoomDialog()));
        opsGrid.add(createStyledButton("❌ Annuler", ERROR_COLOR, e -> showCancelDialog()));
        opsGrid.add(createStyledButton("🔄 Actualiser", new Color(96, 125, 139), e -> refreshAll()));
        opsGrid.add(createStyledButton("🏨 Détails", new Color(0, 150, 136), e -> showRoomsDetail()));
        
        opsPanel.add(opsGrid, BorderLayout.CENTER);
        
        // Stats
        JPanel statsPanel = createButtonSection("Rapports & Statistiques");
        JPanel statsGrid = new JPanel(new GridLayout(1, 4, 10, 0));
        statsGrid.setBackground(CARD_COLOR);
        
        statsGrid.add(createStyledButton("📊 Statistiques", WARNING_COLOR, e -> showPaymentStatistics()));
        statsGrid.add(createStyledButton("💳 Paiements", new Color(156, 39, 176), e -> showRecentPaymentsWindow()));
        statsGrid.add(createStyledButton("💰 Revenus", new Color(0, 188, 212), e -> showRevenueByRoomType()));
        statsGrid.add(createStyledButton("📜 Historique", new Color(121, 85, 72), e -> showReservationHistory()));
        
        statsPanel.add(statsGrid, BorderLayout.CENTER);
        
        // Système
        JPanel systemPanel = createButtonSection("Système");
        JPanel systemGrid = new JPanel(new GridLayout(1, 3, 10, 0));
        systemGrid.setBackground(CARD_COLOR);
        
        systemGrid.add(createStyledButton("💲 Tarifs", ACCENT_COLOR, e -> showPriceManager()));
        systemGrid.add(createStyledButton("🗑️ Effacer", new Color(158, 158, 158), e -> outputArea.setText("")));
        systemGrid.add(createStyledButton("🚪 Quitter", new Color(183, 28, 28), e -> exitApplication()));
        
        systemPanel.add(systemGrid, BorderLayout.CENTER);
        
        mainPanel.add(opsPanel);
        mainPanel.add(statsPanel);
        mainPanel.add(systemPanel);
        
        return mainPanel;
    }
    
    private JPanel createButtonSection(String title) {
        JPanel panel = createCard();
        panel.setLayout(new BorderLayout(0, 10));
        
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        titleLabel.setForeground(TEXT_SECONDARY);
        
        panel.add(titleLabel, BorderLayout.NORTH);
        return panel;
    }
    
    private JButton createStyledButton(String text, Color color, java.awt.event.ActionListener action) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                if (getModel().isPressed()) {
                    g2.setColor(color.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(color.brighter());
                } else {
                    g2.setColor(color);
                }
                
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(0, 45));
        button.addActionListener(action);
        
        return button;
    }
    
    private JPanel createModernRightPanel() {
        JPanel panel = createCard();
        panel.setLayout(new BorderLayout(0, 10));
        
        JLabel consoleTitle = new JLabel("📺 Console de Sortie");
        consoleTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        consoleTitle.setForeground(TEXT_PRIMARY);
        panel.add(consoleTitle, BorderLayout.NORTH);
        
        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        outputArea.setBackground(new Color(30, 30, 30));
        outputArea.setForeground(new Color(0, 255, 100));
        outputArea.setMargin(new Insets(15, 15, 15, 15));
        outputArea.setLineWrap(true);
        outputArea.setWrapStyleWord(true);
        
        JScrollPane scrollPane = new JScrollPane(outputArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(76, 175, 80), 2));
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createModernStatsPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 4, 15, 0));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 0, 0, 0));
        
        statsTotal = createStatCard("🏨 Total", "0", PRIMARY_COLOR);
        statsLibre = createStatCard("✅ Libres", "0", SUCCESS_COLOR);
        statsOccupe = createStatCard("❌ Occupées", "0", ERROR_COLOR);
        statsRevenu = createStatCard("💰 Revenus", "0 MAD", ACCENT_COLOR);
        
        panel.add(statsTotal);
        panel.add(statsLibre);
        panel.add(statsOccupe);
        panel.add(statsRevenu);
        
        return panel;
    }
    
    private JLabel createStatCard(String title, String value, Color color) {
        JPanel card = createCard();
        card.setLayout(new GridLayout(2, 1, 0, 5));
        
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        titleLabel.setForeground(TEXT_SECONDARY);
        
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        valueLabel.setForeground(color);
        
        card.add(titleLabel);
        card.add(valueLabel);
        
        JLabel wrapper = new JLabel();
        wrapper.setLayout(new BorderLayout());
        wrapper.add(card);
        
        return wrapper;
    }
    
    private JPanel createCard() {
        JPanel card = new JPanel();
        card.setBackground(CARD_COLOR);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(230, 230, 230), 1),
            BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));
        return card;
    }
    
    private void loadRoomsData() {
        roomsTableModel.setRowCount(0);
        try {
            rooms = hotelDAO.getAllRooms();
            for (Room room : rooms) {
                String status = room.isReserved() ? "❌ Réservée" : "✅ Libre";
                String type = room.getType().toString();
                String basePrice = getPriceForType(type, false);
                String weekendPrice = getPriceForType(type, true);
                
                roomsTableModel.addRow(new Object[]{
                    room.getNumber(),
                    type,
                    status,
                    basePrice + " MAD",
                    weekendPrice + " MAD"
                });
            }
        } catch (SQLException e) {
            appendOutput("❌ Erreur chargement: " + e.getMessage() + "\n");
        }
    }
    
    private String getPriceForType(String type, boolean weekend) {
        switch (type) {
            case "SINGLE": return weekend ? "600.00" : "500.00";
            case "DOUBLE": return weekend ? "950.00" : "800.00";
            case "SUITE": return weekend ? "1800.00" : "1500.00";
            default: return "0.00";
        }
    }
    
    private void appendOutput(String text) {
        SwingUtilities.invokeLater(() -> {
            outputArea.append(text);
            outputArea.setCaretPosition(outputArea.getDocument().getLength());
        });
    }
    
    private void updateStats() {
        if (rooms == null) return;
        
        int libre = 0, occupe = 0;
        for (Room room : rooms) {
            if (room.isReserved()) occupe++;
            else libre++;
        }
        
        try {
            PaymentDAO.PaymentStats stats = paymentDAO.getPaymentStats();
            updateStatLabel(statsTotal, String.valueOf(rooms.size()));
            updateStatLabel(statsLibre, String.valueOf(libre));
            updateStatLabel(statsOccupe, String.valueOf(occupe));
            updateStatLabel(statsRevenu, String.format("%,.0f MAD", stats.totalRevenue));
        } catch (SQLException e) {
            updateStatLabel(statsTotal, String.valueOf(rooms.size()));
            updateStatLabel(statsLibre, String.valueOf(libre));
            updateStatLabel(statsOccupe, String.valueOf(occupe));
        }
    }
    
    private void updateStatLabel(JLabel wrapper, String value) {
        Component card = wrapper.getComponent(0);
        if (card instanceof JPanel) {
            JPanel panel = (JPanel) card;
            if (panel.getComponentCount() > 1) {
                JLabel valueLabel = (JLabel) panel.getComponent(1);
                valueLabel.setText(value);
            }
        }
    }
    
    private void refreshAll() {
        try {
            hotel.syncRoomsFromDB();
            loadRoomsData();
            updateStats();
            appendOutput("🔄 Données actualisées!\n");
        } catch (Exception e) {
            appendOutput("❌ Erreur: " + e.getMessage() + "\n");
        }
    }
    
    private Room findRoomByNumber(int number) {
        for (Room room : rooms) {
            if (room.getNumber() == number) {
                return room;
            }
        }
        return null;
    }
    
    private void showReservationDialog() {
        JDialog dialog = new JDialog(this, "🛏️ Nouvelle Réservation", true);
        dialog.setSize(500, 250);
        dialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel nameLabel = new JLabel("Nom du client:");
        JTextField nameField = new JTextField();
        
        JLabel roomLabel = new JLabel("Chambre:");
        JComboBox<String> roomCombo = new JComboBox<>();
        
        for (Room room : rooms) {
            if (!room.isReserved()) {
                String info = room.getNumber() + " - " + room.getType() + " (" + 
                             getPriceForType(room.getType().toString(), false) + " MAD)";
                roomCombo.addItem(info);
            }
        }
        
        if (roomCombo.getItemCount() == 0) {
            JOptionPane.showMessageDialog(dialog, "❌ Aucune chambre disponible!");
            dialog.dispose();
            return;
        }
        
        JButton confirmButton = createStyledButton("✅ Confirmer", SUCCESS_COLOR, e -> {
            String clientName = nameField.getText().trim();
            if (clientName.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "⚠️ Veuillez entrer un nom!");
                return;
            }
            
            String selectedItem = (String) roomCombo.getSelectedItem();
            if (selectedItem == null) return;
            
            int roomNumber = Integer.parseInt(selectedItem.split(" - ")[0]);
            Room selectedRoom = findRoomByNumber(roomNumber);
            
            if (selectedRoom != null) {
                appendOutput("\n💳 Réservation: " + clientName + " - Chambre " + roomNumber + "\n");
                
                new Thread(() -> {
                    boolean success = hotel.reserverRoom(clientName, selectedRoom);
                    SwingUtilities.invokeLater(() -> {
                        if (success) {
                            appendOutput("✅ Réservation confirmée!\n");
                        } else {
                            appendOutput("❌ Réservation échouée!\n");
                        }
                        refreshAll();
                    });
                }).start();
            }
            dialog.dispose();
        });
        
        JButton cancelButton = createStyledButton("❌ Annuler", ERROR_COLOR, e -> dialog.dispose());
        
        panel.add(nameLabel);
        panel.add(nameField);
        panel.add(roomLabel);
        panel.add(roomCombo);
        panel.add(new JLabel());
        panel.add(new JLabel());
        panel.add(confirmButton);
        panel.add(cancelButton);
        
        dialog.add(panel);
        dialog.setVisible(true);
    }
    
    private void runSimulation() {
        appendOutput("\n🎬 ╔═══════════════════════════════════╗\n");
        appendOutput("    SIMULATION AUTOMATIQUE - 3 CLIENTS\n");
        appendOutput("╚═══════════════════════════════════╝\n\n");
        
        new Thread(() -> {
            try {
                hotel.syncRoomsFromDB();
                rooms = hotelDAO.getAllRooms();
                
                List<Room> availableRooms = new ArrayList<>();
                for (Room room : rooms) {
                    if (!room.isReserved()) {
                        availableRooms.add(room);
                    }
                }
                
                if (availableRooms.size() < 3) {
                    SwingUtilities.invokeLater(() -> {
                        appendOutput("⚠️ Pas assez de chambres libres (besoin de 3)\n");
                        appendOutput("   Chambres disponibles: " + availableRooms.size() + "\n\n");
                    });
                    return;
                }
                
                Collections.shuffle(availableRooms);
                
                String[] prenoms = {"Alice", "Bob", "Charlie", "Diana", "Eve", "Frank", "Grace", "Henry"};
                String[] noms = {"Martin", "Dubois", "Bernard", "Thomas", "Robert", "Richard", "Petit", "Durand"};
                
                Random random = new Random();
                String client1 = prenoms[random.nextInt(prenoms.length)] + " " + noms[random.nextInt(noms.length)];
                String client2 = prenoms[random.nextInt(prenoms.length)] + " " + noms[random.nextInt(noms.length)];
                String client3 = prenoms[random.nextInt(prenoms.length)] + " " + noms[random.nextInt(noms.length)];
                
                Room room1 = availableRooms.get(0);
                Room room2 = availableRooms.get(1);
                Room room3 = availableRooms.get(2);
                
                SwingUtilities.invokeLater(() -> {
                    appendOutput("👥 Clients créés:\n");
                    appendOutput("   • " + client1 + " → Chambre " + room1.getNumber() + " (" + room1.getType() + ")\n");
                    appendOutput("   • " + client2 + " → Chambre " + room2.getNumber() + " (" + room2.getType() + ")\n");
                    appendOutput("   • " + client3 + " → Chambre " + room3.getNumber() + " (" + room3.getType() + ")\n\n");
                    appendOutput("🚀 Démarrage des réservations simultanées...\n\n");
                });
                
                Consumer<String> guiLogger = (String message) -> {
                    SwingUtilities.invokeLater(() -> appendOutput(message + "\n"));
                };
                
                Thread t1 = new Thread(new ClientTask(client1, hotel, room1, guiLogger));
                Thread t2 = new Thread(new ClientTask(client2, hotel, room2, guiLogger));
                Thread t3 = new Thread(new ClientTask(client3, hotel, room3, guiLogger));
                
                t1.start();
                Thread.sleep(50);
                t2.start();
                Thread.sleep(50);
                t3.start();
                
                t1.join();
                t2.join();
                t3.join();
                
                SwingUtilities.invokeLater(() -> {
                    appendOutput("\n╔═══════════════════════════════════╗\n");
                    appendOutput("✅ SIMULATION TERMINÉE!\n");
                    appendOutput("╚═══════════════════════════════════╝\n\n");
                    refreshAll();
                    appendOutput("🔄 Données actualisées!\n\n");
                });
                
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    appendOutput("❌ Erreur simulation: " + e.getMessage() + "\n");
                    e.printStackTrace();
                });
            }
        }).start();
    }
    
    private void showRoomsDetail() {
        JDialog dialog = new JDialog(this, "🏨 Détail des Chambres", true);
        dialog.setSize(600, 400);
        dialog.setLocationRelativeTo(this);
        
        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        textArea.setMargin(new Insets(10, 10, 10, 10));
        
        StringBuilder sb = new StringBuilder();
        sb.append("╔══════════════════════════════════╗\n");
        sb.append("║   📋 ÉTAT DES CHAMBRES          ║\n");
        sb.append("╚══════════════════════════════════╝\n\n");
        
        for (Room r : rooms) {
            sb.append(String.format("🚪 Chambre %d (%s)\n", r.getNumber(), r.getType()));
            sb.append(String.format("   Statut: %s\n", r.isReserved() ? "❌ Réservée" : "✅ Libre"));
            sb.append(String.format("   Prix: %s MAD (semaine) / %s MAD (weekend)\n\n",
                getPriceForType(r.getType().toString(), false),
                getPriceForType(r.getType().toString(), true)));
        }
        
        textArea.setText(sb.toString());
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        dialog.add(scrollPane);
        dialog.setVisible(true);
    }
    
    private void showPaymentStatistics() {
        try {
            PaymentDAO.PaymentStats stats = paymentDAO.getPaymentStats();
            
            String message = String.format(
                "╔══════════════════════════════════════╗\n" +
                "║   📊 STATISTIQUES DE PAIEMENT       ║\n" +
                "╚══════════════════════════════════════╝\n\n" +
                "💳 TRANSACTIONS:\n" +
                "  Total: %d\n" +
                "  ✅ Réussis: %d (%.1f%%)\n" +
                "  ❌ Échoués: %d (%.1f%%)\n" +
                "  ⏳ En attente: %d\n" +
                "  💵 Remboursés: %d\n\n" +
                "💰 REVENUS:\n" +
                "  Total: %,.2f MAD\n" +
                "  Moyen/trans: %,.2f MAD\n\n" +
                "⏱️ PERFORMANCE:\n" +
                "  Temps moyen: %d ms",
                stats.totalPayments,
                stats.successfulPayments,
                stats.totalPayments > 0 ? (stats.successfulPayments * 100.0 / stats.totalPayments) : 0,
                stats.failedPayments,
                stats.totalPayments > 0 ? (stats.failedPayments * 100.0 / stats.totalPayments) : 0,
                stats.pendingPayments,
                stats.refundedPayments,
                stats.totalRevenue,
                stats.successfulPayments > 0 ? stats.totalRevenue.doubleValue() / stats.successfulPayments : 0,
                stats.avgProcessingTime
            );
            
            JTextArea textArea = new JTextArea(message);
            textArea.setEditable(false);
            textArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
            
            JScrollPane scrollPane = new JScrollPane(textArea);
            scrollPane.setPreferredSize(new Dimension(400, 400));
            
            JOptionPane.showMessageDialog(this, scrollPane, 
                "Statistiques Détaillées", JOptionPane.INFORMATION_MESSAGE);
            
            appendOutput("📊 Statistiques affichées\n");
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erreur: " + e.getMessage(), 
                "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void showRecentPaymentsWindow() {
        try {
            List<PaymentDAO.Payment> payments = paymentDAO.getRecentPayments(15);
            
            JDialog dialog = new JDialog(this, "💳 Paiements Récents", true);
            dialog.setSize(800, 500);
            dialog.setLocationRelativeTo(this);
            
            String[] columns = {"Transaction ID", "Client", "Chambre", "Montant", "Statut", "Temps"};
            DefaultTableModel model = new DefaultTableModel(columns, 0);
            
            for (PaymentDAO.Payment p : payments) {
                String statusIcon = p.status.equals("SUCCESS") ? "✅" : 
                                   p.status.equals("FAILED") ? "❌" : "⏳";
                model.addRow(new Object[]{
                    p.transactionId,
                    p.clientName,
                    p.roomNumber,
                    String.format("%.2f MAD", p.amount),
                    statusIcon + " " + p.status,
                    p.processingTime + " ms"
                });
            }
            
            JTable table = new JTable(model);
            table.setRowHeight(25);
            JScrollPane scrollPane = new JScrollPane(table);
            
            dialog.add(scrollPane);
            dialog.setVisible(true);
            
            appendOutput("💳 Paiements récents affichés\n");
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erreur: " + e.getMessage());
        }
    }
    
    private void showRevenueByRoomType() {
        try {
            List<PaymentDAO.RoomTypeStats> stats = paymentDAO.getPaymentsByRoomType();
            
            JDialog dialog = new JDialog(this, "💰 Revenus par Type", true);
            dialog.setSize(700, 400);
            dialog.setLocationRelativeTo(this);
            
            String[] columns = {"Type", "Total Paiements", "Réussis", "Taux Succès", "Revenu Total"};
            DefaultTableModel model = new DefaultTableModel(columns, 0);
            
            for (PaymentDAO.RoomTypeStats s : stats) {
                double rate = s.totalPayments > 0 ? (s.successfulPayments * 100.0 / s.totalPayments) : 0;
                model.addRow(new Object[]{
                    "🏨 " + s.roomType,
                    s.totalPayments,
                    s.successfulPayments,
                    String.format("%.1f%%", rate),
                    String.format("%,.2f MAD", s.totalRevenue)
                });
            }
            
            JTable table = new JTable(model);
            table.setRowHeight(30);
            table.setFont(new Font("Arial", Font.PLAIN, 13));
            JScrollPane scrollPane = new JScrollPane(table);
            
            dialog.add(scrollPane);
            dialog.setVisible(true);
            
            appendOutput("💰 Revenus par type affichés\n");
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erreur: " + e.getMessage());
        }
    }
    
    private void showReservationHistory() {
        try {
            java.sql.Connection conn = DatabaseConnection.getConnection();
            String sql = "SELECT r.reservation_id, c.name, rm.room_number, rm.room_type, " +
                        "r.reservation_date, r.status, r.payment_status " +
                        "FROM reservations r " +
                        "JOIN clients c ON r.client_id = c.client_id " +
                        "JOIN rooms rm ON r.room_id = rm.room_id " +
                        "ORDER BY r.reservation_date DESC LIMIT 20";
            
            java.sql.Statement stmt = conn.createStatement();
            java.sql.ResultSet rs = stmt.executeQuery(sql);
            
            JDialog dialog = new JDialog(this, "📜 Historique Réservations", true);
            dialog.setSize(900, 500);
            dialog.setLocationRelativeTo(this);
            
            String[] columns = {"ID", "Client", "Chambre", "Type", "Date", "Statut", "Paiement"};
            DefaultTableModel model = new DefaultTableModel(columns, 0);
            
            while (rs.next()) {
                String statusIcon = rs.getString("status").equals("ACTIVE") ? "✅" : "❌";
                String payIcon = rs.getString("payment_status").equals("SUCCESS") ? "💳" : "⚠️";
                
                model.addRow(new Object[]{
                    "#" + rs.getInt("reservation_id"),
                    rs.getString("name"),
                    rs.getInt("room_number"),
                    rs.getString("room_type"),
                    rs.getString("reservation_date").substring(0, 19),
                    statusIcon + " " + rs.getString("status"),
                    payIcon + " " + rs.getString("payment_status")
                });
            }
            
            JTable table = new JTable(model);
            table.setRowHeight(25);
            JScrollPane scrollPane = new JScrollPane(table);
            
            dialog.add(scrollPane);
            dialog.setVisible(true);
            
            rs.close();
            stmt.close();
            
            appendOutput("📜 Historique affiché\n");
            
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erreur: " + e.getMessage());
        }
    }
    
    private void showPriceManager() {
        JDialog dialog = new JDialog(this, "💲 Gestion des Tarifs", true);
        dialog.setSize(500, 400);
        dialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new GridLayout(5, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel typeLabel = new JLabel("Type de chambre:");
        JComboBox<String> typeCombo = new JComboBox<>(new String[]{"SINGLE", "DOUBLE", "SUITE"});
        
        JLabel baseLabel = new JLabel("Prix semaine (MAD):");
        JTextField baseField = new JTextField();
        
        JLabel weekendLabel = new JLabel("Prix weekend (MAD):");
        JTextField weekendField = new JTextField();
        
        JButton updateButton = createStyledButton("✅ Mettre à Jour", SUCCESS_COLOR, e -> {
            try {
                String type = (String) typeCombo.getSelectedItem();
                double base = Double.parseDouble(baseField.getText());
                double weekend = Double.parseDouble(weekendField.getText());
                
                paymentDAO.updateRoomPrice(type, 
                    new BigDecimal(base), 
                    new BigDecimal(weekend));
                
                JOptionPane.showMessageDialog(dialog, "✅ Tarifs mis à jour!");
                appendOutput(String.format("💲 Tarifs %s: %.2f / %.2f MAD\n", type, base, weekend));
                
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "❌ Erreur: " + ex.getMessage());
            }
        });
        
        JButton closeButton = createStyledButton("❌ Fermer", ERROR_COLOR, e -> dialog.dispose());
        
        panel.add(typeLabel);
        panel.add(typeCombo);
        panel.add(baseLabel);
        panel.add(baseField);
        panel.add(weekendLabel);
        panel.add(weekendField);
        panel.add(new JLabel());
        panel.add(new JLabel());
        panel.add(updateButton);
        panel.add(closeButton);
        
        dialog.add(panel);
        dialog.setVisible(true);
    }
    
    private void exitApplication() {
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Êtes-vous sûr de vouloir quitter?",
            "Confirmation",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );
        
        if (confirm == JOptionPane.YES_OPTION) {
            appendOutput("\n👋 Fermeture du système...\n");
            DatabaseConnection.closeConnection();
            System.exit(0);
        }
    }
    
    
    private void showChangeRoomDialog() {
        JDialog dialog = new JDialog(this, "🔄 Changer de Chambre", true);
        dialog.setSize(450, 300);
        dialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new GridLayout(5, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel nameLabel = new JLabel("Nom du client:");
        JTextField nameField = new JTextField();
        
        JLabel oldRoomLabel = new JLabel("Ancienne chambre:");
        JComboBox<String> oldRoomCombo = new JComboBox<>();
        
        JLabel newRoomLabel = new JLabel("Nouvelle chambre:");
        JComboBox<String> newRoomCombo = new JComboBox<>();
        
        for (Room room : rooms) {
            String info = room.getNumber() + " - " + room.getType();
            if (room.isReserved()) {
                oldRoomCombo.addItem(info + " (Occupée)");
            } else {
                newRoomCombo.addItem(info + " (Libre)");
            }
        }
        
        JButton confirmButton = createStyledButton("✅ Confirmer", SUCCESS_COLOR, e -> {
            String clientName = nameField.getText().trim();
            if (clientName.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "⚠️ Nom requis!");
                return;
            }
            
            String oldItem = (String) oldRoomCombo.getSelectedItem();
            String newItem = (String) newRoomCombo.getSelectedItem();
            if (oldItem == null || newItem == null) return;
            
            int oldNum = Integer.parseInt(oldItem.split(" - ")[0]);
            int newNum = Integer.parseInt(newItem.split(" - ")[0]);
            
            Room oldRoom = findRoomByNumber(oldNum);
            Room newRoom = findRoomByNumber(newNum);
            
            if (oldRoom != null && newRoom != null) {
                appendOutput("\n🔄 Changement: " + clientName + " - " + oldNum + " → " + newNum + "\n");
                new Thread(() -> {
                    boolean success = hotel.changeRoom(clientName, oldRoom, newRoom);
                    SwingUtilities.invokeLater(() -> {
                        appendOutput(success ? "✅ Changement réussi!\n" : "❌ Changement échoué!\n");
                        refreshAll();
                    });
                }).start();
            }
            dialog.dispose();
        });
        
        JButton cancelButton = createStyledButton("❌ Annuler", ERROR_COLOR, e -> dialog.dispose());
        
        panel.add(nameLabel);
        panel.add(nameField);
        panel.add(oldRoomLabel);
        panel.add(oldRoomCombo);
        panel.add(newRoomLabel);
        panel.add(newRoomCombo);
        panel.add(new JLabel());
        panel.add(new JLabel());
        panel.add(confirmButton);
        panel.add(cancelButton);
        
        dialog.add(panel);
        dialog.setVisible(true);
    }
    
    private void showCancelDialog() {
        JDialog dialog = new JDialog(this, "❌ Annuler Réservation", true);
        dialog.setSize(400, 200);
        dialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel nameLabel = new JLabel("Nom du client:");
        JTextField nameField = new JTextField();
        
        JLabel roomLabel = new JLabel("Chambre:");
        JComboBox<String> roomCombo = new JComboBox<>();
        
        for (Room room : rooms) {
            if (room.isReserved()) {
                roomCombo.addItem(room.getNumber() + " - " + room.getType());
            }
        }
        
        if (roomCombo.getItemCount() == 0) {
            JOptionPane.showMessageDialog(dialog, "✅ Aucune chambre occupée!");
            dialog.dispose();
            return;
        }
        
        JButton confirmButton = createStyledButton("✅ Confirmer", SUCCESS_COLOR, e -> {
            String clientName = nameField.getText().trim();
            if (clientName.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "⚠️ Nom requis!");
                return;
            }
            
            String selectedItem = (String) roomCombo.getSelectedItem();
            if (selectedItem == null) return;
            
            int roomNumber = Integer.parseInt(selectedItem.split(" - ")[0]);
            Room selectedRoom = findRoomByNumber(roomNumber);
            
            if (selectedRoom != null) {
                appendOutput("\n❌ Annulation: " + clientName + " - Chambre " + roomNumber + "\n");
                new Thread(() -> {
                    hotel.cancelReservation(clientName, selectedRoom);
                    SwingUtilities.invokeLater(() -> {
                        appendOutput("✅ Réservation annulée!\n");
                        refreshAll();
                    });
                }).start();
            }
            dialog.dispose();
        });
        
        JButton cancelButton = createStyledButton("❌ Annuler", ERROR_COLOR, e -> dialog.dispose());
        
        panel.add(nameLabel);
        panel.add(nameField);
        panel.add(roomLabel);
        panel.add(roomCombo);
        panel.add(confirmButton);
        panel.add(cancelButton);
        
        dialog.add(panel);
        dialog.setVisible(true);
    }
    
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        SwingUtilities.invokeLater(() -> {
            HotelManagementGUI gui = new HotelManagementGUI();
            gui.setVisible(true);
        });
    }
}