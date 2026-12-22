package Tanks;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Checks the game rules on a flat map, without opening a window.
 */
class GameRulesTest {

    private static final int GROUND = 400;

    private App app;
    private Tank a, b, c, d;

    @BeforeEach
    void setUp() {
        app = new App();
        app.sketchPath(System.getProperty("user.dir"));
        App.layoutScaled = new char[App.HEIGHT][896];
        for (int y = 0; y < App.HEIGHT; y++) {
            Arrays.fill(App.layoutScaled[y], y >= GROUND ? 'X' : ' ');
        }
        App.scaledHeight = App.HEIGHT;
        App.scaledWidth = 896;
        App.tanks.clear();
        App.projectiles.clear();
        a = addTank('A', 100);
        b = addTank('B', 300);
        c = addTank('C', 500);
        d = addTank('D', 700);
        App.currentTank = a;
    }

    private Tank addTank(char name, int x) {
        Tank tank = new Tank(x, GROUND - App.CELLHEIGHT, new int[]{0, 0, 0}, name);
        App.tanks.add(tank);
        return tank;
    }

    private Projectile shell(float x, float y, float dx, float dy, Tank owner) {
        Projectile projectile = new Projectile(x, y, 0, new int[]{0, 0, 0}, 0, 0, owner);
        projectile.dx = dx;
        projectile.dy = dy;
        return projectile;
    }

    /** Runs the parts of a frame that change the game, without drawing. */
    private void frame() {
        for (Tank tank : App.tanks) {
            tank.tankFall();
        }
        app.updateTurn();
        app.checkLevelEnd();
    }

    @Test
    void directHitDealsMaxDamageOnce() {
        Projectile shell = shell(304, GROUND - 60, 0, 0, a);
        int frames = 0;
        while (!shell.advance()) {
            assertTrue(++frames < 100, "shell never landed");
        }
        shell.explode();
        int health = b.getTankHealth();
        shell.explode();

        assertEquals(health, b.getTankHealth(), "a second explosion must do nothing");
        int damage = 100 - health;
        assertTrue(damage > Projectile.MAX_DAMAGE * 0.8 && damage <= Projectile.MAX_DAMAGE, "damage " + damage);
        assertEquals(damage, a.getScore());
    }

    @Test
    void fastShellHitsTankInsteadOfPassingThrough() {
        Projectile shell = shell(200, GROUND - 6, 60, 0, a);
        assertFalse(shell.advance());
        assertTrue(shell.advance());
        assertTrue(shell.rx < 300, "stopped at the near side of the tank, not at " + shell.rx);
    }

    @Test
    void shellDoesNotHitItsOwnerOnTheWayOut() {
        a.angle = (float) -(Math.PI / 2);
        assertFalse(shell(104, GROUND - 8, 0, 9, a).advance());
    }

    @Test
    void tankStopsAtBothEdges() {
        for (int i = 0; i < 1000; i++) {
            a.setTankFuel(100);
            a.moveLeft();
            d.setTankFuel(100);
            d.moveRight();
        }
        assertEquals(Tank.MIN_X, a.getTankX());
        assertEquals(Tank.MAX_X, d.getTankX());
        a.setTankFuel(100);
        a.moveLeft();
        assertEquals(100, a.getTankFuel(), "pushing against the edge is free");
    }

    @Test
    void killingAnEarlierPlayerDoesNotSkipATurn() {
        App.currentTank = c;
        a.setTankHealth(0);
        app.nextTurn();
        assertSame(d, App.currentTank);
        assertEquals(3, App.tanks.size());
    }

    @Test
    void killingYourselfPassesTheTurnOn() {
        App.currentTank = b;
        b.addScore(50);
        b.setTankHealth(0);
        app.nextTurn();
        assertSame(c, App.currentTank);
        assertEquals(0, b.getScore());
    }

    @Test
    void lastOpponentDyingFromTheFallEndsTheLevel() {
        App.tanks.remove(c);
        App.tanks.remove(d);
        b.parachute = 0;
        b.setTankHealth(3);
        b.fallExplosion();
        for (int y = 0; y < App.HEIGHT; y++) { // Dig a hole under B
            App.layoutScaled[y][300] = y >= GROUND + 60 ? 'X' : ' ';
        }
        App.projectiles.add(shell(0, 100, 0, 0, a));
        frame();
        assertFalse(app.isLevelOver);
        App.projectiles.clear();
        app.endShot();
        for (int i = 0; i < 60; i++) {
            frame();
        }
        assertTrue(app.isLevelOver);
        assertEquals(Arrays.asList(a), App.tanks);
    }

    @Test
    void craterIsSmoothAndRepeatable() {
        Projectile first = shell(400, GROUND + 5, 0, 0, a);
        first.explode();
        int[] surface = new int[200];
        for (int i = 0; i < surface.length; i++) {
            surface[i] = App.surfaceAt(300 + i);
        }
        int lowest = 100;
        for (int i = 1; i < surface.length; i++) {
            assertTrue(Math.abs(surface[i] - surface[i - 1]) <= 8, "cliff at column " + (300 + i));
            if (i <= lowest) {
                assertTrue(surface[i] >= surface[i - 1], "spike at column " + (300 + i));
            } else {
                assertTrue(surface[i] <= surface[i - 1], "spike at column " + (300 + i));
            }
        }
        assertEquals(GROUND, surface[0]);
        assertTrue(surface[lowest] > GROUND + 25);
    }

    @Test
    void craterLeavesNoFloatingTerrain() {
        shell(400, GROUND + 60, 0, 0, a).explode();
        for (int x = 360; x < 440; x++) {
            for (int y = App.surfaceAt(x); y < App.HEIGHT; y++) {
                assertEquals('X', App.layoutScaled[y][x]);
            }
        }
    }

    @Test
    void everyLevelReachesTheBottomOfTheWindow() {
        for (String level : new String[]{"level1.txt", "level2.txt", "level3.txt"}) {
            app.buildTerrain(level);
            assertTrue(App.layoutScaled.length >= App.HEIGHT, level);
            for (int x = 0; x < App.WIDTH; x++) {
                assertEquals('X', App.layoutScaled[App.HEIGHT - 1][x], level + " column " + x);
            }
        }
    }

    private long dirt() {
        long total = 0;
        for (int x = 0; x < App.scaledWidth; x++) {
            total += App.HEIGHT - App.surfaceAt(x);
        }
        return total;
    }

    @Test
    void shotsBelowACliffBringItDown() {
        app.buildTerrain("level1.txt");
        for (int x : new int[]{575, 560, 580, 570}) {
            shell(x, App.surfaceAt(x) + 3, 0, 0, a).explode();
        }
        for (int x = 480; x < 640; x++) {
            int step = Math.abs(App.surfaceAt(x) - App.surfaceAt(x - 1));
            assertTrue(step <= Terrain.MAX_SLOPE + 2, "step of " + step + " at column " + x);
        }
    }

    @Test
    void slideMovesDirtWithoutLosingIt() {
        for (int x = 400; x < 500; x++) { // A plateau with sheer sides
            for (int y = 250; y < GROUND; y++) {
                App.layoutScaled[y][x] = 'X';
            }
        }
        long before = dirt();
        Terrain.settleCrater(App.layoutScaled, 390, 410);
        assertTrue(Math.abs(dirt() - before) < 60, "dirt changed by " + (dirt() - before));
        assertEquals(250, App.surfaceAt(480), "the far side was not touched");
        assertEquals(150, App.surfaceAt(500) - App.surfaceAt(499), "the far cliff still stands");
    }

    @Test
    void slidingDirtLiftsTanksAndTrees() {
        b.x = 395; // At the foot of a cliff
        App.layoutScaled[GROUND - 1][392] = 'T';
        for (int x = 400; x < 500; x++) {
            for (int y = 200; y < GROUND; y++) {
                App.layoutScaled[y][x] = 'X';
            }
        }
        shell(415, 230, 0, 0, a).explode();
        assertTrue(App.surfaceAt(395) < GROUND, "dirt slid down");
        assertTrue(b.getTankY() + App.CELLHEIGHT <= App.surfaceAt(395), "tank is buried");
        assertEquals('T', App.layoutScaled[App.surfaceAt(392) - 1][392]);
    }
}
