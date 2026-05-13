import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;

public class TetrisGame extends JFrame {
    public TetrisGame() {
        GameField field = new GameField();
        add(field);
        setTitle("Java Tetris Professional");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TetrisGame());
    }
}

class GameField extends JPanel implements ActionListener {
    private enum State { TITLE, PLAYING, GAMEOVER }
    private State currentState = State.TITLE;

    private final int ROWS = 20, COLS = 12, TILE_SIZE = 30;
    private final int SIDE_PANEL_WIDTH = 180;
    
    private int[][] board;
    private Timer timer, speedUpTimer;
    private Mino currentMino, nextMino, holdMino;
    private boolean canHold = true;
    private int score = 0, level = 1, currentDelay = 600;
    private String difficultyName = "";

    public GameField() {
        setPreferredSize(new Dimension(COLS * TILE_SIZE + SIDE_PANEL_WIDTH, ROWS * TILE_SIZE));
        setFocusable(true);
        
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (currentState == State.TITLE) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_1 -> startGame(600, "EASY");
                        case KeyEvent.VK_2 -> startGame(500, "HARD");
                        case KeyEvent.VK_3 -> startGame(300, "V.HARD");
                    }
                } else if (currentState == State.PLAYING) {
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_LEFT -> moveMino(-1, 0);
                        case KeyEvent.VK_RIGHT -> moveMino(1, 0);
                        case KeyEvent.VK_DOWN -> moveMino(0, 1);
                        case KeyEvent.VK_UP -> rotateMino();
                        case KeyEvent.VK_SPACE -> hardDrop();
                        case KeyEvent.VK_C -> holdBlock();
                    }
                } else if (currentState == State.GAMEOVER && e.getKeyCode() == KeyEvent.VK_R) {
                    currentState = State.TITLE;
                }
                repaint();
            }
        });
    }

    private void startGame(int initialDelay, String diffName) {
        board = new int[ROWS][COLS];
        score = 0; level = 1;
        currentDelay = initialDelay;
        difficultyName = diffName;
        currentState = State.PLAYING;
        holdMino = null;
        nextMino = new Mino();
        spawnMino();

        if (timer != null) timer.stop();
        if (speedUpTimer != null) speedUpTimer.stop();

        timer = new Timer(currentDelay, this);
        timer.start();

        speedUpTimer = new Timer(30000, e -> {
            level++;
            currentDelay = Math.max(80, (int)(currentDelay * 0.9));
            timer.setDelay(currentDelay);
        });
        speedUpTimer.start();
    }

    private void spawnMino() {
        currentMino = nextMino;
        nextMino = new Mino();
        currentMino.x = COLS / 2 - 2;
        currentMino.y = 0;
        canHold = true;
        if (checkCollision(currentMino.x, currentMino.y, currentMino.shape)) {
            currentState = State.GAMEOVER;
            timer.stop();
            speedUpTimer.stop();
        }
    }

    private boolean checkCollision(int nx, int ny, int[][] shape) {
        for (int[] p : shape) {
            int tx = nx + p[0], ty = ny + p[1];
            if (tx < 0 || tx >= COLS || ty >= ROWS) return true;
            if (ty >= 0 && board[ty][tx] != 0) return true;
        }
        return false;
    }

    private void moveMino(int dx, int dy) {
        if (!checkCollision(currentMino.x + dx, currentMino.y + dy, currentMino.shape)) {
            currentMino.x += dx; currentMino.y += dy;
        } else if (dy > 0) { lockMino(); }
    }

    private void rotateMino() {
        int[][] rotated = currentMino.getRotatedShape();
        if (!checkCollision(currentMino.x, currentMino.y, rotated)) currentMino.shape = rotated;
    }

    private void hardDrop() {
        currentMino.y = getGhostY();
        lockMino();
    }

    private int getGhostY() {
        int gy = currentMino.y;
        while (!checkCollision(currentMino.x, gy + 1, currentMino.shape)) gy++;
        return gy;
    }

    private void lockMino() {
        for (int[] p : currentMino.shape) {
            int tx = currentMino.x + p[0], ty = currentMino.y + p[1];
            if (ty >= 0) board[ty][tx] = 1;
        }
        clearLines();
        spawnMino();
    }

    private void clearLines() {
        int lines = 0;
        for (int r = ROWS - 1; r >= 0; r--) {
            boolean full = true;
            for (int c = 0; c < COLS; c++) if (board[r][c] == 0) { full = false; break; }
            if (full) {
                for (int y = r; y > 0; y--) System.arraycopy(board[y - 1], 0, board[y], 0, COLS);
                for (int c = 0; c < COLS; c++) board[0][c] = 0;
                lines++; r++;
            }
        }
        if (lines > 0) score += Math.pow(2, lines - 1) * 100 * level;
    }

    private void holdBlock() {
        if (!canHold) return;
        if (holdMino == null) {
            holdMino = new Mino(currentMino.type); spawnMino();
        } else {
            MinoType temp = currentMino.type;
            currentMino = new Mino(holdMino.type);
            holdMino = new Mino(temp);
            currentMino.x = COLS / 2 - 2; currentMino.y = 0;
        }
        canHold = false;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (currentState == State.PLAYING) { moveMino(0, 1); repaint(); }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (currentState == State.TITLE) {
            drawTitleScreen(g);
        } else {
            drawGameScreen(g);
        }
    }

    private void drawTitleScreen(Graphics g) {
        g.setColor(new Color(30, 30, 50));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 40));
        g.drawString("JAVA TETRIS", 60, 150);
        g.setFont(new Font("SansSerif", Font.PLAIN, 20));
        g.drawString("SELECT DIFFICULTY:", 80, 260);
        g.setColor(Color.CYAN); g.drawString("1: EASY", 120, 310);
        g.setColor(Color.ORANGE); g.drawString("2: HARD", 120, 350);
        g.setColor(Color.RED); g.drawString("3: V.HARD", 120, 390);
    }

    private void drawGameScreen(Graphics g) {
        int boardWidth = COLS * TILE_SIZE;
        // 盤面背景
        g.setColor(new Color(45, 45, 45));
        g.fillRect(0, 0, boardWidth, getHeight());
        // サイドパネル背景
        g.setColor(new Color(30, 35, 50));
        g.fillRect(boardWidth, 0, SIDE_PANEL_WIDTH, getHeight());
        // 境界線
        g.setColor(Color.LIGHT_GRAY);
        g.drawLine(boardWidth, 0, boardWidth, getHeight());

        // 固定ブロック
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (board[r][c] != 0) drawSquare(g, c * TILE_SIZE, r * TILE_SIZE, Color.GRAY, false);
            }
        }

        // アクティブミノ
        if (currentMino != null && currentState != State.GAMEOVER) {
            int gy = getGhostY();
            for (int[] p : currentMino.shape) drawSquare(g, (currentMino.x + p[0]) * TILE_SIZE, (gy + p[1]) * TILE_SIZE, currentMino.color, true);
            for (int[] p : currentMino.shape) drawSquare(g, (currentMino.x + p[0]) * TILE_SIZE, (currentMino.y + p[1]) * TILE_SIZE, currentMino.color, false);
        }

        // UIテキスト
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        int tx = boardWidth + 20;
        g.drawString("MODE: " + difficultyName, tx, 40);
        g.drawString("LEVEL: " + level, tx, 70);
        g.drawString("SCORE: " + score, tx, 100);
        g.drawString("NEXT", tx, 160);
        drawPreview(g, nextMino, tx + 20, 180);
        g.drawString("HOLD (C)", tx, 300);
        if (holdMino != null) drawPreview(g, holdMino, tx + 20, 320);

        if (currentState == State.GAMEOVER) {
            g.setColor(new Color(0, 0, 0, 200));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Color.RED);
            g.setFont(new Font("SansSerif", Font.BOLD, 30));
            g.drawString("GAME OVER", boardWidth/2 - 80, 250);
            g.setColor(Color.WHITE);
            g.drawString("Press 'R' to Title", boardWidth/2 - 90, 300);
        }
    }

    private void drawSquare(Graphics g, int x, int y, Color color, boolean isGhost) {
        if (isGhost) {
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 80));
            g.drawRect(x + 2, y + 2, TILE_SIZE - 4, TILE_SIZE - 4);
        } else {
            g.setColor(color);
            g.fillRect(x + 1, y + 1, TILE_SIZE - 2, TILE_SIZE - 2);
            g.setColor(color.brighter());
            g.drawRect(x + 1, y + 1, TILE_SIZE - 2, TILE_SIZE - 2);
        }
    }

    private void drawPreview(Graphics g, Mino mino, int startX, int startY) {
        for (int[] p : mino.type.coords) drawSquare(g, startX + p[0] * 20, startY + p[1] * 20, mino.color, false);
    }
}

enum MinoType {
    O(new int[][]{{0,0}, {1,0}, {0,1}, {1,1}}, Color.YELLOW),
    I(new int[][]{{0,1}, {1,1}, {2,1}, {3,1}}, Color.CYAN),
    T(new int[][]{{1,0}, {0,1}, {1,1}, {2,1}}, Color.MAGENTA),
    L(new int[][]{{2,1}, {0,2}, {1,2}, {2,2}}, Color.ORANGE),
    J(new int[][]{{0,1}, {0,2}, {1,2}, {2,2}}, Color.BLUE),
    S(new int[][]{{1,1}, {2,1}, {0,2}, {1,2}}, Color.GREEN),
    Z(new int[][]{{0,1}, {1,1}, {1,2}, {2,2}}, Color.RED);
    final int[][] coords; final Color color;
    MinoType(int[][] coords, Color color) { this.coords = coords; this.color = color; }
}

class Mino {
    int x, y; int[][] shape; Color color; MinoType type;
    public Mino() { this(MinoType.values()[new Random().nextInt(MinoType.values().length)]); }
    public Mino(MinoType type) {
        this.type = type; this.shape = new int[4][2];
        for(int i=0; i<4; i++) this.shape[i] = type.coords[i].clone();
        this.color = type.color;
    }
    public int[][] getRotatedShape() {
        int[][] rotated = new int[4][2];
        for (int i = 0; i < 4; i++) {
            rotated[i][0] = 1 - (shape[i][1] - 1);
            rotated[i][1] = 1 + (shape[i][0] - 1);
        }
        return rotated;
    }
}