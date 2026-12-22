package Tanks;

import java.util.Arrays;

/**
 * Keeps slopes natural. Dirt that is too steep slides down onto the lower ground next to it,
 * so no terrain is created or lost.
 */
final class Terrain {

    /** Steepest slope that loose dirt can hold, in pixels down per pixel across */
    static final double MAX_SLOPE = 3;

    private static final int MAX_PASSES = 20000;
    private static final double TOLERANCE = 0.05;

    private Terrain() {
    }

    /**
     * Lets the ground around a new crater slide until it is no longer too steep. A cliff that
     * loses its support slides as well, but ground the slide does not reach stays as it is.
     * @param minX, first column of the crater
     * @param maxX, last column of the crater
     */
    static void settleCrater(char[][] map, int minX, int maxX) {
        double[] before = surfaces(map);
        double[] rows = before.clone();
        slide(rows, minX, maxX);
        // The slide can reach past the crater, so round off everything that moved
        int from = minX;
        int to = maxX;
        for (int x = 0; x < rows.length; x++) {
            if (Math.abs(rows[x] - before[x]) > 0.5) {
                from = Math.min(from, x);
                to = Math.max(to, x);
            }
        }
        apply(map, average(rows, Math.max(0, from - 4), Math.min(rows.length - 1, to + 4), 4));
    }

    /** @return the row of the highest terrain pixel in every column */
    private static double[] surfaces(char[][] map) {
        double[] rows = new double[map[0].length];
        for (int x = 0; x < rows.length; x++) {
            int y = 0;
            while (y < map.length && map[y][x] != 'X') {
                y++;
            }
            rows[x] = y;
        }
        return rows;
    }

    /**
     * Moves dirt from high columns to their lower neighbours. Starts with the columns from minX
     * to maxX and spreads to a neighbour only when dirt moves between the two.
     */
    private static void slide(double[] rows, int minX, int maxX) {
        boolean[] loose = new boolean[rows.length];
        Arrays.fill(loose, minX, maxX + 1, true);
        boolean moved = true;
        for (int pass = 0; moved && pass < MAX_PASSES; pass++) {
            moved = false;
            for (int i = 1; i < rows.length; i++) {
                int x = pass % 2 == 0 ? i : rows.length - i; // Alternate direction so both sides settle alike
                double step = rows[x] - rows[x - 1]; // Rows count downwards
                double excess = Math.abs(step) - MAX_SLOPE;
                if ((loose[x] || loose[x - 1]) && excess > TOLERANCE) {
                    double amount = Math.signum(step) * excess / 2;
                    rows[x] -= amount;
                    rows[x - 1] += amount;
                    loose[x] = true;
                    loose[x - 1] = true;
                    moved = true;
                }
            }
        }
    }

    /**
     * Averages each column from minX to maxX with its neighbours on both sides
     */
    private static double[] average(double[] rows, int minX, int maxX, int reach) {
        double[] result = rows.clone();
        for (int x = minX; x <= maxX; x++) {
            // Use the same reach on both sides, so the edge of the map does not tilt
            int side = Math.min(reach, Math.min(x, rows.length - 1 - x));
            double sum = 0;
            for (int i = x - side; i <= x + side; i++) {
                sum += rows[i];
            }
            result[x] = sum / (2 * side + 1);
        }
        return result;
    }

    /**
     * Writes the surface back to the map. Trees move with the ground they stand on.
     */
    private static void apply(char[][] map, double[] rows) {
        for (int x = 0; x < rows.length; x++) {
            boolean tree = false;
            for (char[] row : map) {
                tree |= row[x] == 'T';
            }
            int surface = (int) Math.round(rows[x]);
            for (int y = 0; y < map.length; y++) {
                map[y][x] = y >= surface ? 'X' : ' ';
            }
            if (tree && surface > 0) {
                map[surface - 1][x] = 'T';
            }
        }
    }
}
