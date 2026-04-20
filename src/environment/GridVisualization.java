// src/environment/GridVisualization.java

package environment;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class GridVisualization extends JFrame {
    private GridPanel panel;

    public GridVisualization(Grid grid) {
        try {
            SwingUtilities.invokeAndWait(() -> {
                setTitle("Visualisation : Colonie de Fourmis");
                setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                setSize(600, 600);
                setLocationRelativeTo(null);

                panel = new GridPanel(grid);
                add(panel);
                setVisible(true);
            });
        } catch (Exception e) {
            throw new IllegalStateException("Impossible d'initialiser la visualisation", e);
        }
    }

    public void refresh() {
        if (panel != null) {
            SwingUtilities.invokeLater(panel::repaint);
        }
    }

    private class GridPanel extends JPanel {
        private final Grid grid;
        private static final int CELL_SIZE = 10;

        public GridPanel(Grid grid) {
            this.grid = grid;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;

            double[][] pheromones = grid.getPheromoneMap();

            for (int i = 0; i < pheromones.length; i++) {
                for (int j = 0; j < pheromones[0].length; j++) {
                    double pheromone = pheromones[i][j];
                    int intensity = (int) Math.min(255, pheromone * 10 + (pheromone > 0 ? 50 : 0));
                    Color color = pheromone > 0
                        ? new Color(255, 255 - intensity, 0)
                        : Color.WHITE;

                    g2.setColor(color);
                    g2.fillRect(i * CELL_SIZE, j * CELL_SIZE, CELL_SIZE, CELL_SIZE);

                    g2.setColor(new Color(230, 230, 230));
                    g2.drawRect(i * CELL_SIZE, j * CELL_SIZE, CELL_SIZE, CELL_SIZE);
                }
            }

            g2.setColor(Color.BLUE);
            Position nest = grid.getNestPosition();
            g2.fillRect(nest.x * CELL_SIZE + 2, nest.y * CELL_SIZE + 2, CELL_SIZE - 4, CELL_SIZE - 4);

            g2.setColor(Color.RED);
            Position food = grid.getFoodPosition();
            g2.fillRect(food.x * CELL_SIZE + 2, food.y * CELL_SIZE + 2, CELL_SIZE - 4, CELL_SIZE - 4);

            g2.setColor(Color.BLACK);
            Map<String, Position> ants = grid.getAntPositions();
            for (Position p : ants.values()) {
                g2.fillOval(p.x * CELL_SIZE + 3, p.y * CELL_SIZE + 3, CELL_SIZE - 6, CELL_SIZE - 6);
            }
        }
    }
}
