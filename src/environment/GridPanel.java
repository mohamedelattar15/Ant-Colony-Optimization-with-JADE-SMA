// src/environment/GridPanel.java

package environment;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Map;
import javax.swing.JPanel;
import utils.Constants;

/**
 * Panneau de rendu de la grille avec heatmap des phéromones.
 */
public class GridPanel extends JPanel {

    private final Grid grid;
    private final int cellSize;
    private final double trailScale = 8.0;
    private Map<String, Position> antPositions;
    private java.util.List<Position> bestPath = new java.util.ArrayList<>();

    public GridPanel(Grid grid, int cellSize) {
        this.grid = grid;
        this.cellSize = cellSize;
        setPreferredSize(new java.awt.Dimension(
                Constants.GRID_WIDTH * cellSize,
                Constants.GRID_HEIGHT * cellSize));
        setBackground(Color.WHITE);
    }

    public void setAntPositions(Map<String, Position> antPositions) {
        this.antPositions = antPositions;
    }

    public void setBestPath(java.util.List<Position> path) {
        this.bestPath = (path == null) ? new java.util.ArrayList<>() : path;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double[][] pheromones = grid.getPheromoneMap();

        // Couche 1 : Heatmap des phéromones
        for (int i = 0; i < pheromones.length; i++) {
            for (int j = 0; j < pheromones[0].length; j++) {
                int px = i * cellSize;
                int py = j * cellSize;

                double trail = pheromones[i][j];
                if (trail > 0.01) {
                    double intensity = 1.0 - Math.exp(-trail / trailScale);
                    int r = (int) (255);
                    int gv = (int) (255 * (1.0 - intensity * 0.6));
                    int b = (int) (255 * (1.0 - intensity * 0.85));
                    g2.setColor(new Color(r, gv, b));
                } else {
                    g2.setColor(new Color(248, 248, 252));
                }
                g2.fillRect(px, py, cellSize, cellSize);
                g2.setColor(new Color(235, 235, 238));
                g2.drawRect(px, py, cellSize, cellSize);
            }
        }

        // Couche 2 : Meilleur chemin (bleu)
        if (bestPath.size() > 1) {
            g2.setColor(new Color(30, 80, 220, 120));
            g2.setStroke(new java.awt.BasicStroke(Math.max(2, cellSize / 4)));
            for (int k = 0; k < bestPath.size() - 1; k++) {
                Position a = bestPath.get(k);
                Position b = bestPath.get(k + 1);
                int ax = a.x * cellSize + cellSize / 2;
                int ay = a.y * cellSize + cellSize / 2;
                int bx = b.x * cellSize + cellSize / 2;
                int by = b.y * cellSize + cellSize / 2;
                g2.drawLine(ax, ay, bx, by);
            }
            g2.setStroke(new java.awt.BasicStroke(1));
        }

        // Couche 3 : Nid (bleu)
        Position nest = grid.getNestPosition();
        g2.setColor(new Color(30, 100, 200));
        g2.fillRect(nest.x * cellSize + 2, nest.y * cellSize + 2, cellSize - 4, cellSize - 4);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(9, cellSize / 3)));
        g2.drawString("N", nest.x * cellSize + cellSize / 3, nest.y * cellSize + cellSize * 2 / 3);

        // Couche 3 : Nourriture (rouge)
        Position food = grid.getFoodPosition();
        g2.setColor(new Color(200, 50, 50));
        g2.fillRect(food.x * cellSize + 2, food.y * cellSize + 2, cellSize - 4, cellSize - 4);
        g2.setColor(Color.WHITE);
        g2.drawString("F", food.x * cellSize + cellSize / 3, food.y * cellSize + cellSize * 2 / 3);

        // Couche 4 : Fourmis (noir)
        if (antPositions != null && !antPositions.isEmpty()) {
            int antSize = Math.max(5, cellSize / 2);
            g2.setColor(Color.BLACK);
            for (Position p : antPositions.values()) {
                int cx = p.x * cellSize + cellSize / 2;
                int cy = p.y * cellSize + cellSize / 2;
                g2.fillOval(cx - antSize / 2, cy - antSize / 2, antSize, antSize);
            }
        }
    }
}
