package ui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import service.FlashcardManager;
import model.Flashcard;

public class MainFrame extends JFrame {

    // ── Palette ───────────────────────────────────────────────
    static final Color BG_DARK    = new Color(15, 14, 23);
    static final Color BG_CARD    = new Color(26, 26, 46);
    static final Color BG_ANSWER  = new Color(30, 20, 10);
    static final Color ACCENT     = new Color(255, 137, 6);
    static final Color TEXT_WHITE = new Color(255, 255, 254);
    static final Color TEXT_MUTED = new Color(167, 169, 190);
    static final Color BORDER_CLR = new Color(255, 255, 255, 20);
    static final Color GREEN      = new Color(151, 196, 89);
    static final Color RED_SOFT   = new Color(240, 149, 149);

    // ── Fonts ─────────────────────────────────────────────────
    static final Font FONT_BODY  = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font FONT_TITLE = new Font("Georgia",  Font.BOLD,  20);
    static final Font FONT_Q     = new Font("Georgia",  Font.PLAIN, 22);
    static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);

    // ── State ─────────────────────────────────────────────────
    private final FlashcardManager manager  = new FlashcardManager();
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> cardList    = new JList<>(listModel);
    private Queue<Flashcard> studyQueue     = new LinkedList<>();
    private boolean studyMode               = false;

    // ── Study-area widgets ────────────────────────────────────
    private JLabel       counterLabel;
    private FlipCard     flipCard;
    private JPanel       studyControls;
    private FlatButton   correctBtn, wrongBtn;
    private JProgressBar progressBar;
    private JLabel       statusLabel;
    private JLabel       modeTag;
    private FlatButton   startBtn;

    // ─────────────────────────────────────────────────────────
    public MainFrame() {
        setTitle("Flashcard App");
        setSize(860, 600);
        setMinimumSize(new Dimension(700, 480));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout());

        add(buildTopBar(),    BorderLayout.NORTH);
        add(buildBody(),      BorderLayout.CENTER);
        add(buildBottomBar(), BorderLayout.SOUTH);

        manager.loadFromFile("cards.txt");
        refreshList();
        showEmpty();
    }

    // ─────────────────────────────────────────────────────────
    //  TOP BAR
    // ─────────────────────────────────────────────────────────
    private JPanel buildTopBar() {
        JPanel bar = darkPanel(new BorderLayout());
        bar.setBorder(new CompoundBorder(
            new MatteBorder(0, 0, 1, 0, BORDER_CLR),
            new EmptyBorder(12, 24, 12, 24)
        ));

        JLabel title = new JLabel("Flashcards");
        title.setFont(FONT_TITLE);
        title.setForeground(ACCENT);

        JPanel actions = darkPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        startBtn = new FlatButton("Start Study", false, e -> toggleStudy());
        actions.add(startBtn);
        actions.add(new FlatButton("+ Add Card", true, e -> showAddDialog()));

        bar.add(title,   BorderLayout.WEST);
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    // ─────────────────────────────────────────────────────────
    //  BODY
    // ─────────────────────────────────────────────────────────
    private JSplitPane buildBody() {
        JSplitPane split = new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT, buildSidebar(), buildStudyArea());
        split.setDividerLocation(240);
        split.setDividerSize(1);
        split.setBorder(null);
        split.setBackground(BORDER_CLR);
        return split;
    }

    // ── Sidebar ───────────────────────────────────────────────
    private JPanel buildSidebar() {
        JPanel panel = darkPanel(new BorderLayout());
        panel.setBorder(new MatteBorder(0, 0, 0, 1, BORDER_CLR));

        JLabel header = new JLabel("YOUR CARDS");
        header.setFont(FONT_SMALL);
        header.setForeground(TEXT_MUTED);
        header.setBorder(new EmptyBorder(14, 20, 8, 20));

        cardList.setBackground(BG_DARK);
        cardList.setForeground(TEXT_MUTED);
        cardList.setFont(FONT_BODY);
        cardList.setSelectionBackground(new Color(255, 137, 6, 30));
        cardList.setSelectionForeground(ACCENT);
        cardList.setFixedCellHeight(38);
        cardList.setBorder(new EmptyBorder(0, 12, 0, 12));
        cardList.setCellRenderer(new SidebarCellRenderer());
        cardList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !studyMode) {
                int i = cardList.getSelectedIndex();
                if (i >= 0) showBrowseCard(i);
            }
        });

        JScrollPane scroll = new JScrollPane(cardList);
        scroll.setBorder(null);
        scroll.setBackground(BG_DARK);
        scroll.getViewport().setBackground(BG_DARK);

        FlatButton deleteBtn = new FlatButton("Delete selected", false, e -> deleteSelected()) {
            @Override Color normalBg() { return BG_DARK; }
            @Override Color hoverBg()  { return new Color(180, 40, 40, 40); }
            @Override Color normalFg() { return TEXT_MUTED; }
            @Override Color hoverFg()  { return RED_SOFT; }
        };
        deleteBtn.setBorder(new CompoundBorder(
            new MatteBorder(1, 0, 0, 0, BORDER_CLR),
            new EmptyBorder(10, 16, 10, 16)
        ));

        panel.add(header,    BorderLayout.NORTH);
        panel.add(scroll,    BorderLayout.CENTER);
        panel.add(deleteBtn, BorderLayout.SOUTH);
        return panel;
    }

    // ── Study area ────────────────────────────────────────────
    private JPanel buildStudyArea() {
        JPanel outer = darkPanel(new BorderLayout());

        progressBar = new JProgressBar(0, 100);
        progressBar.setValue(0);
        progressBar.setPreferredSize(new Dimension(0, 3));
        progressBar.setBackground(new Color(255, 255, 255, 15));
        progressBar.setForeground(ACCENT);
        progressBar.setBorderPainted(false);
        outer.add(progressBar, BorderLayout.NORTH);

        JPanel center = darkPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;

        JPanel cardWrap = darkPanel(null);
        cardWrap.setLayout(new BoxLayout(cardWrap, BoxLayout.Y_AXIS));

        counterLabel = centeredLabel("", FONT_SMALL, TEXT_MUTED);
        counterLabel.setBorder(new EmptyBorder(0, 0, 16, 0));

        flipCard = new FlipCard();
        flipCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel hint = centeredLabel("click card to flip", FONT_SMALL, new Color(255, 255, 255, 40));
        hint.setBorder(new EmptyBorder(10, 0, 0, 0));

        studyControls = darkPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        studyControls.setBorder(new EmptyBorder(20, 0, 0, 0));

        correctBtn = new FlatButton("Correct", false, e -> markCorrect()) {
            @Override Color normalFg() { return GREEN; }
            @Override Color hoverFg()  { return GREEN; }
            @Override Color hoverBg()  { return new Color(99, 153, 34, 40); }
        };
        wrongBtn = new FlatButton("Wrong", false, e -> markWrong()) {
            @Override Color normalFg() { return RED_SOFT; }
            @Override Color hoverFg()  { return RED_SOFT; }
            @Override Color hoverBg()  { return new Color(226, 75, 74, 35); }
        };
        studyControls.add(correctBtn);
        studyControls.add(wrongBtn);
        studyControls.setVisible(false);

        cardWrap.add(counterLabel);
        cardWrap.add(flipCard);
        cardWrap.add(hint);
        cardWrap.add(studyControls);

        center.add(cardWrap, gbc);
        outer.add(center, BorderLayout.CENTER);
        return outer;
    }

    // ─────────────────────────────────────────────────────────
    //  BOTTOM BAR
    // ─────────────────────────────────────────────────────────
    private JPanel buildBottomBar() {
        JPanel bar = darkPanel(new BorderLayout());
        bar.setBorder(new CompoundBorder(
            new MatteBorder(1, 0, 0, 0, BORDER_CLR),
            new EmptyBorder(10, 24, 10, 24)
        ));

        statusLabel = new JLabel("0 cards");
        statusLabel.setFont(FONT_SMALL);
        statusLabel.setForeground(new Color(255, 255, 255, 64));

        modeTag = new JLabel("  Browse  ");
        modeTag.setFont(FONT_SMALL);
        modeTag.setForeground(ACCENT);
        modeTag.setOpaque(true);
        modeTag.setBackground(new Color(255, 137, 6, 30));
        modeTag.setBorder(new EmptyBorder(3, 10, 3, 10));

        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(modeTag,     BorderLayout.EAST);
        return bar;
    }

    // ─────────────────────────────────────────────────────────
    //  DISPLAY LOGIC
    // ─────────────────────────────────────────────────────────
    private void showEmpty() {
        counterLabel.setText("");
        flipCard.setCard("", "", false);
        flipCard.setEnabled(false);
        studyControls.setVisible(false);
        progressBar.setValue(0);
    }

    private void showBrowseCard(int i) {
        Flashcard card = manager.getCards().get(i);
        int total      = manager.getCards().size();
        counterLabel.setText("Card " + (i + 1) + " of " + total);
        flipCard.setCard(card.getQuestion(), card.getAnswer(), false);
        flipCard.setEnabled(true);
        studyControls.setVisible(false);
        progressBar.setValue(total > 0 ? (int) Math.round((i + 1.0) / total * 100) : 0);
    }

    private void nextStudyCard() {
        int remaining = studyQueue.size();
        int total     = manager.getCards().size();
        if (remaining == 0) {
            counterLabel.setText("All done!");
            flipCard.setCard("You reviewed all " + total + " cards!", "", false);
            flipCard.setEnabled(false);
            studyControls.setVisible(false);
            progressBar.setValue(100);
            studyMode = false;
            startBtn.setText("Start Study");
            modeTag.setText("  Browse  ");
            return;
        }
        Flashcard card = studyQueue.peek();
        int done       = total - remaining;
        progressBar.setValue(total > 0 ? (int) Math.round(done * 100.0 / total) : 0);
        counterLabel.setText((done + 1) + " of " + total);
        flipCard.setCard(card.getQuestion(), card.getAnswer(), false);
        flipCard.setEnabled(true);
        studyControls.setVisible(false);
        flipCard.setFlipCallback(() -> studyControls.setVisible(true));
    }

    private void markCorrect() {
        studyQueue.poll();
        nextStudyCard();
    }

    private void markWrong() {
        Flashcard card = studyQueue.poll();
        if (card != null) studyQueue.add(card);
        nextStudyCard();
    }

    private void toggleStudy() {
        if (!studyMode) {
            if (manager.getCards().isEmpty()) return;
            studyMode = true;
            studyQueue = new LinkedList<>(manager.getCards());
            startBtn.setText("Stop Study");
            modeTag.setText("  Study Mode  ");
            nextStudyCard();
        } else {
            studyMode = false;
            studyQueue.clear();
            startBtn.setText("Start Study");
            modeTag.setText("  Browse  ");
            studyControls.setVisible(false);
            int i = cardList.getSelectedIndex();
            if (i >= 0) showBrowseCard(i); else showEmpty();
        }
    }

    // ─────────────────────────────────────────────────────────
    //  CRUD
    // ─────────────────────────────────────────────────────────
    private void showAddDialog() {
        JDialog dialog = new JDialog(this, "New Flashcard", true);
        dialog.setUndecorated(true);
        dialog.setSize(340, 270);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(new Color(255, 255, 255, 40));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 16, 16);
                g2.dispose();
            }
        };
        root.setOpaque(false);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(24, 24, 24, 24));

        JLabel heading = new JLabel("New flashcard");
        heading.setFont(new Font("Georgia", Font.BOLD, 18));
        heading.setForeground(TEXT_WHITE);
        heading.setAlignmentX(LEFT_ALIGNMENT);

        JTextField qField = dialogField();
        JTextArea  aArea  = dialogArea();

        JScrollPane aScroll = new JScrollPane(aArea);
        aScroll.setOpaque(false);
        aScroll.getViewport().setOpaque(false);
        aScroll.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 40)));
        aScroll.setAlignmentX(LEFT_ALIGNMENT);
        aScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(LEFT_ALIGNMENT);
        btnRow.add(new FlatButton("Cancel", false, e -> dialog.dispose()));
        btnRow.add(new FlatButton("Add card", true, e -> {
            String q = qField.getText().trim();
            String a = aArea.getText().trim();
            if (!q.isEmpty() && !a.isEmpty()) {
                manager.addCard(new Flashcard(q, a));
                manager.saveToFile("cards.txt");
                refreshList();
                int last = manager.getCards().size() - 1;
                cardList.setSelectedIndex(last);
                showBrowseCard(last);
                dialog.dispose();
            }
        }));

        content.add(heading);
        content.add(Box.createVerticalStrut(16));
        content.add(qField);
        content.add(Box.createVerticalStrut(10));
        content.add(aScroll);
        content.add(Box.createVerticalStrut(16));
        content.add(btnRow);

        root.add(content, BorderLayout.CENTER);
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void deleteSelected() {
        int i = cardList.getSelectedIndex();
        if (i < 0) return;
        manager.deleteCard(i);
        manager.saveToFile("cards.txt");
        refreshList();
        int next = Math.min(i, manager.getCards().size() - 1);
        if (next >= 0) { cardList.setSelectedIndex(next); showBrowseCard(next); }
        else showEmpty();
    }

    private void refreshList() {
        listModel.clear();
        for (Flashcard c : manager.getCards()) listModel.addElement(c.getQuestion());
        int n = manager.getCards().size();
        statusLabel.setText(n + " card" + (n != 1 ? "s" : ""));
    }

    // ─────────────────────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────────────────────
    private JPanel darkPanel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(BG_DARK);
        p.setOpaque(true);
        return p;
    }

    private JLabel centeredLabel(String text, Font font, Color color) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(font);
        l.setForeground(color);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private JTextField dialogField() {
        JTextField f = new JTextField();
        f.setFont(FONT_BODY);
        f.setForeground(TEXT_WHITE);
        f.setBackground(new Color(40, 40, 65));
        f.setCaretColor(TEXT_WHITE);
        f.setBorder(new CompoundBorder(
            BorderFactory.createLineBorder(new Color(255, 255, 255, 40)),
            new EmptyBorder(7, 10, 7, 10)
        ));
        f.setAlignmentX(LEFT_ALIGNMENT);
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return f;
    }

    private JTextArea dialogArea() {
        JTextArea a = new JTextArea(3, 20);
        a.setFont(FONT_BODY);
        a.setForeground(TEXT_WHITE);
        a.setBackground(new Color(40, 40, 65));
        a.setCaretColor(TEXT_WHITE);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setOpaque(true);
        a.setBorder(new EmptyBorder(8, 10, 8, 10));
        return a;
    }

    // ─────────────────────────────────────────────────────────
    //  INNER CLASSES
    // ─────────────────────────────────────────────────────────

    /**
     * FlipCard — a clickable card that instantly toggles between
     * question and answer when clicked.
     *
     * Demonstrates INHERITANCE (extends JPanel) and
     * ENCAPSULATION (flip state is fully private).
     */
    static class FlipCard extends JPanel {

        private String  question      = "";
        private String  answer        = "";
        private boolean showingAnswer = false;
        private Runnable flipCallback = null;

        private static final int CARD_W = 440;
        private static final int CARD_H = 240;
        private static final int RADIUS = 20;

        FlipCard() {
            setPreferredSize(new Dimension(CARD_W, CARD_H));
            setMaximumSize(new Dimension(CARD_W, CARD_H));
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (isEnabled() && !question.isEmpty()) {
                        showingAnswer = !showingAnswer;
                        if (showingAnswer && flipCallback != null) {
                            flipCallback.run();
                        }
                        repaint();
                    }
                }
            });
        }

        /** Load a new card and reset to front (question) face. */
        void setCard(String question, String answer, boolean showAnswer) {
            this.question      = question;
            this.answer        = answer;
            this.showingAnswer = showAnswer;
            this.flipCallback  = null;
            repaint();
        }

        /** Optional callback fired when the card is flipped to the answer side. */
        void setFlipCallback(Runnable callback) {
            this.flipCallback = callback;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Background
            Color bgColor = showingAnswer ? BG_ANSWER : BG_CARD;
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, w, h, RADIUS, RADIUS);

            // Border
            g2.setColor(showingAnswer
                ? new Color(255, 137, 6, 60)
                : new Color(255, 255, 255, 25));
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, RADIUS, RADIUS);

            // Top label
            String label      = showingAnswer ? "ANSWER" : "TERM";
            Color  labelColor = showingAnswer
                ? new Color(255, 137, 6, 160)
                : new Color(167, 169, 190, 180);
            g2.setFont(FONT_SMALL);
            g2.setColor(labelColor);
            FontMetrics fm = g2.getFontMetrics();
            int lx = (w - fm.stringWidth(label)) / 2;
            g2.drawString(label, lx, 36);

            // Main text
            String mainText  = showingAnswer ? answer   : question;
            Color  mainColor = showingAnswer ? ACCENT   : TEXT_WHITE;
            Font   mainFont  = showingAnswer ? FONT_BODY : FONT_Q;

            drawCenteredWrappedText(g2, mainText, mainFont, mainColor,
                30, 60, w - 60, h - 80);

            g2.dispose();
        }

        private void drawCenteredWrappedText(Graphics2D g2, String text,
                Font font, Color color, int x, int y, int maxW, int maxH) {
            if (text == null || text.isEmpty()) return;
            g2.setFont(font);
            g2.setColor(color);
            FontMetrics fm = g2.getFontMetrics();

            java.util.List<String> lines = new ArrayList<>();
            String[] words = text.split(" ");
            StringBuilder line = new StringBuilder();
            for (String word : words) {
                String test = line.length() == 0 ? word : line + " " + word;
                if (fm.stringWidth(test) <= maxW) {
                    line = new StringBuilder(test);
                } else {
                    if (line.length() > 0) lines.add(line.toString());
                    line = new StringBuilder(word);
                }
            }
            if (line.length() > 0) lines.add(line.toString());

            int lineH  = fm.getHeight();
            int totalH = lines.size() * lineH;
            int startY = y + (maxH - totalH) / 2 + fm.getAscent();

            for (String l : lines) {
                int lx = x + (maxW - fm.stringWidth(l)) / 2;
                g2.drawString(l, lx, startY);
                startY += lineH;
            }
        }
    }

    // ─────────────────────────────────────────────────────────

    /**
     * FlatButton — custom-painted button with smooth hover.
     * Demonstrates INHERITANCE and ENCAPSULATION.
     */
    static class FlatButton extends JButton {
        private boolean hovered = false;
        private final boolean primary;

        FlatButton(String text, boolean primary, ActionListener action) {
            super(text);
            this.primary = primary;
            setFont(FONT_BODY);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(7, 18, 7, 18));
            setForeground(normalFg());
            addActionListener(action);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true;  repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
            });
        }

        Color normalBg() { return primary ? ACCENT               : new Color(255, 255, 255, 15); }
        Color hoverBg()  { return primary ? new Color(224, 120, 0) : new Color(255, 255, 255, 30); }
        Color normalFg() { return primary ? BG_DARK              : TEXT_MUTED; }
        Color hoverFg()  { return primary ? BG_DARK              : TEXT_WHITE; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hovered ? hoverBg() : normalBg());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            if (!primary) {
                g2.setColor(new Color(255, 255, 255, hovered ? 40 : 20));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, getHeight(), getHeight());
            }
            g2.dispose();
            setForeground(hovered ? hoverFg() : normalFg());
            super.paintComponent(g);
        }
    }

    /**
     * SidebarCellRenderer — custom list cell appearance.
     * Demonstrates INHERITANCE: extends DefaultListCellRenderer.
     */
    static class SidebarCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(
                JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {

            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            row.setOpaque(true);
            row.setBorder(new EmptyBorder(0, 8, 0, 8));
            row.setBackground(isSelected ? new Color(255, 137, 6, 30) : BG_DARK);

            JLabel dot = new JLabel("●");
            dot.setFont(new Font("Segoe UI", Font.PLAIN, 7));
            dot.setForeground(isSelected ? ACCENT : new Color(255, 255, 255, 50));

            JLabel text = new JLabel(value.toString());
            text.setFont(FONT_BODY);
            text.setForeground(isSelected ? ACCENT : TEXT_MUTED);

            row.add(dot);
            row.add(text);
            return row;
        }
    }
}