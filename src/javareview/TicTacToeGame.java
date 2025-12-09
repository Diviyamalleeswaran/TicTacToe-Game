package javareview;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Stack;

public class TicTacToeGame extends JFrame {
    private int boardSize;
    private JButton[][] boardButtons;
    private char[][] boardState;
    private boolean isXTurn = true;
    private Timer turnTimer;
    private int timeLeft = 5;
    private JLabel timerLabel;
    private Stack<Move> moveHistory = new Stack<>();
    private Stack<Move> redoHistory = new Stack<>();
    private JButton undoButton;
    private JButton redoButton;
    private JButton blockButton;
    private JButton extraTurnButton;
    private JButton swapButton;
    private boolean blockUsed = false;
    private boolean extraTurnUsed = false;
    private boolean swapUsed = false;
    private boolean extraTurnActive = false;

    // Colors
    private final Color X_COLOR = Color.BLUE;
    private final Color O_COLOR = Color.RED;
    private final Color BLOCK_COLOR = Color.GRAY;
    private final Color EMPTY_COLOR = Color.WHITE;
    private final Color HOVER_COLOR = Color.LIGHT_GRAY;
    private final Color BACKGROUND_COLOR = Color.CYAN;

    public TicTacToeGame() {
        // Prompt for board size
        String sizeInput = JOptionPane.showInputDialog(this, "Enter board size (any positive integer):");
        try {
            boardSize = Integer.parseInt(sizeInput);
            if (boardSize <= 0) {
                JOptionPane.showMessageDialog(this, "Invalid size. Defaulting to 3.");
                boardSize = 3;
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid input. Defaulting to 3.");
            boardSize = 3;
        }

        boardState = new char[boardSize][boardSize];
        boardButtons = new JButton[boardSize][boardSize];
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                boardState[i][j] = ' ';
            }
        }

        setTitle("Tic Tac Toe - Board Size: " + boardSize);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BACKGROUND_COLOR);

        // Timer label
        timerLabel = new JLabel("Time left: 5 seconds", SwingConstants.CENTER);
        timerLabel.setFont(new Font("Arial", Font.BOLD, 16));
        timerLabel.setForeground(Color.BLACK);
        add(timerLabel, BorderLayout.NORTH);

        // Board panel
        JPanel boardPanel = new JPanel(new GridLayout(boardSize, boardSize, 5, 5));
        boardPanel.setBackground(BACKGROUND_COLOR);
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                boardButtons[i][j] = new JButton(" ");
                boardButtons[i][j].setFont(new Font("Arial", Font.BOLD, 40));
                boardButtons[i][j].setBackground(EMPTY_COLOR);
                boardButtons[i][j].setFocusPainted(false);
                boardButtons[i][j].setBorder(BorderFactory.createRaisedBevelBorder());
                boardButtons[i][j].addActionListener(new CellClickListener(i, j));
                // Hover effect
                boardButtons[i][j].addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        JButton btn = (JButton) e.getSource();
                        if (btn.getText().equals(" ")) {
                            btn.setBackground(HOVER_COLOR);
                        }
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        JButton btn = (JButton) e.getSource();
                        if (btn.getText().equals(" ")) {
                            btn.setBackground(EMPTY_COLOR);
                        }
                    }
                });
                boardPanel.add(boardButtons[i][j]);
            }
        }
        add(boardPanel, BorderLayout.CENTER);

        // Control panel
        JPanel controlPanel = new JPanel();
        controlPanel.setBackground(BACKGROUND_COLOR);
        undoButton = new JButton("Undo");
        undoButton.setBackground(Color.YELLOW);
        undoButton.addActionListener(e -> undoMove());
        redoButton = new JButton("Redo");
        redoButton.setBackground(Color.GREEN);
        redoButton.addActionListener(e -> redoMove());
        blockButton = new JButton("Block Opponent");
        blockButton.setBackground(Color.ORANGE);
        blockButton.addActionListener(e -> blockOpponent());
        extraTurnButton = new JButton("Extra Turn");
        extraTurnButton.setBackground(Color.PINK);
        extraTurnButton.addActionListener(e -> extraTurn());
        swapButton = new JButton("Swap Cell");
        swapButton.setBackground(Color.MAGENTA);
        swapButton.addActionListener(e -> swapCell());
        controlPanel.add(undoButton);
        controlPanel.add(redoButton);
        controlPanel.add(blockButton);
        controlPanel.add(extraTurnButton);
        controlPanel.add(swapButton);
        add(controlPanel, BorderLayout.SOUTH);

        // Timer
        turnTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                timeLeft--;
                timerLabel.setText("Time left: " + timeLeft + " seconds");
                if (timeLeft == 0) {
                    switchTurn();
                }
            }
        });

        startTurn();
        pack();
        setVisible(true);
    }

    private void startTurn() {
        timeLeft = 5;
        timerLabel.setText("Time left: 5 seconds");
        turnTimer.start();
    }

    private void switchTurn() {
        turnTimer.stop();
        isXTurn = !isXTurn;
        if (!extraTurnActive) {
            extraTurnActive = false;
        } else {
            extraTurnActive = false;
            isXTurn = !isXTurn; // Revert if extra turn was used
        }
        startTurn();
    }

    private void makeMove(int row, int col) {
        if (boardState[row][col] == ' ') {
            char player = isXTurn ? 'X' : 'O';
            boardState[row][col] = player;
            boardButtons[row][col].setText(String.valueOf(player));
            boardButtons[row][col].setForeground(player == 'X' ? X_COLOR : O_COLOR);
            boardButtons[row][col].setBackground(EMPTY_COLOR);
            moveHistory.push(new Move(row, col, player));
            redoHistory.clear();
            turnTimer.stop();
            if (checkWin(player)) {
                JOptionPane.showMessageDialog(this, "Congratulations! Player " + player + " won!");
                resetGame();
            } else if (isBoardFull()) {
                JOptionPane.showMessageDialog(this, "It's a draw!");
                resetGame();
            } else {
                if (!extraTurnActive) {
                    switchTurn();
                } else {
                    extraTurnActive = false;
                }
            }
        }
    }

    private boolean checkWin(char player) {
        // Check rows for n in a row
        for (int i = 0; i < boardSize; i++) {
            int count = 0;
            for (int j = 0; j < boardSize; j++) {
                if (boardState[i][j] == player) {
                    count++;
                    if (count == boardSize) return true;
                } else {
                    count = 0;
                }
            }
        }
        // Check columns for n in a row
        for (int j = 0; j < boardSize; j++) {
            int count = 0;
            for (int i = 0; i < boardSize; i++) {
                if (boardState[i][j] == player) {
                    count++;
                    if (count == boardSize) return true;
                } else {
                    count = 0;
                }
            }
        }
        // Check main diagonal
        int count = 0;
        for (int i = 0; i < boardSize; i++) {
            if (boardState[i][i] == player) {
                count++;
                if (count == boardSize) return true;
            } else {
                count = 0;
            }
        }
        // Check anti-diagonal
        count = 0;
        for (int i = 0; i < boardSize; i++) {
            if (boardState[i][boardSize - 1 - i] == player) {
                count++;
                if (count == boardSize) return true;
            } else {
                count = 0;
            }
        }
        return false;
    }

    private boolean isBoardFull() {
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                if (boardState[i][j] == ' ') return false;
            }
        }
        return true;
    }

    private void resetGame() {
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                boardState[i][j] = ' ';
                boardButtons[i][j].setText(" ");
                boardButtons[i][j].setBackground(EMPTY_COLOR);
                boardButtons[i][j].setForeground(Color.BLACK);
            }
        }
        moveHistory.clear();
        redoHistory.clear();
        isXTurn = true;
        blockUsed = false;
        extraTurnUsed = false;
        swapUsed = false;
        extraTurnActive = false;
        startTurn();
    }

    private void undoMove() {
        if (!moveHistory.isEmpty()) {
            Move lastMove = moveHistory.pop();
            boardState[lastMove.row][lastMove.col] = ' ';
            boardButtons[lastMove.row][lastMove.col].setText(" ");
            boardButtons[lastMove.row][lastMove.col].setBackground(EMPTY_COLOR);
            boardButtons[lastMove.row][lastMove.col].setForeground(Color.BLACK);
            redoHistory.push(lastMove);
            switchTurn();
        }
    }

    private void redoMove() {
        if (!redoHistory.isEmpty()) {
            Move redoMove = redoHistory.pop();
            makeMove(redoMove.row, redoMove.col);
        }
    }

    private void blockOpponent() {
        if (!blockUsed) {
            String rowInput = JOptionPane.showInputDialog(this, "Enter row to block (0-" + (boardSize-1) + "):");
            String colInput = JOptionPane.showInputDialog(this, "Enter col to block (0-" + (boardSize-1) + "):");
            try {
                int row = Integer.parseInt(rowInput);
                int col = Integer.parseInt(colInput);
                if (row >= 0 && row < boardSize && col >= 0 && col < boardSize && boardState[row][col] == ' ') {
                    boardState[row][col] = 'B';
                    boardButtons[row][col].setText("B");
                    boardButtons[row][col].setForeground(BLOCK_COLOR);
                    boardButtons[row][col].setBackground(Color.DARK_GRAY);
                    blockUsed = true;
                    switchTurn();
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid cell or already occupied.");
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Invalid input.");
            }
        }
    }

    private void extraTurn() {
        if (!extraTurnUsed) {
            extraTurnActive = true;
            extraTurnUsed = true;
        }
    }

    private void swapCell() {
        if (!swapUsed) {
            String row1Input = JOptionPane.showInputDialog(this, "Enter row1 (0-" + (boardSize-1) + "):");
            String col1Input = JOptionPane.showInputDialog(this, "Enter col1 (0-" + (boardSize-1) + "):");
            String row2Input = JOptionPane.showInputDialog(this, "Enter row2 (0-" + (boardSize-1) + "):");
            String col2Input = JOptionPane.showInputDialog(this, "Enter col2 (0-" + (boardSize-1) + "):");
            try {
                int r1 = Integer.parseInt(row1Input);
                int c1 = Integer.parseInt(col1Input);
                int r2 = Integer.parseInt(row2Input);
                int c2 = Integer.parseInt(col2Input);
                if (r1 >= 0 && r1 < boardSize && c1 >= 0 && c1 < boardSize &&
                    r2 >= 0 && r2 < boardSize && c2 >= 0 && c2 < boardSize) {
                    char temp = boardState[r1][c1];
                    boardState[r1][c1] = boardState[r2][c2];
                    boardState[r2][c2] = temp;
                    boardButtons[r1][c1].setText(String.valueOf(boardState[r1][c1]));
                    boardButtons[r2][c2].setText(String.valueOf(boardState[r2][c2]));
                    // Update colors
                    updateButtonColor(r1, c1);
                    updateButtonColor(r2, c2);
                    swapUsed = true;
                    switchTurn();
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid cells.");
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Invalid input.");
            }
        }
    }

    private void updateButtonColor(int row, int col) {
        char state = boardState[row][col];
        if (state == 'X') {
            boardButtons[row][col].setForeground(X_COLOR);
            boardButtons[row][col].setBackground(EMPTY_COLOR);
        } else if (state == 'O') {
            boardButtons[row][col].setForeground(O_COLOR);
            boardButtons[row][col].setBackground(EMPTY_COLOR);
        } else if (state == 'B') {
            boardButtons[row][col].setForeground(BLOCK_COLOR);
            boardButtons[row][col].setBackground(Color.DARK_GRAY);
        } else {
            boardButtons[row][col].setForeground(Color.BLACK);
            boardButtons[row][col].setBackground(EMPTY_COLOR);
        }
    }

    private class CellClickListener implements ActionListener {
        private int row, col;

        public CellClickListener(int row, int col) {
            this.row = row;
            this.col = col;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            makeMove(row, col);
        }
    }

    private static class Move {
        int row, col;
        char player;

        Move(int row, int col, char player) {
            this.row = row;
            this.col = col;
            this.player = player;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(TicTacToeGame::new);
    }
}
