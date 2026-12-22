package Tanks;

import processing.core.PApplet;

public class Projectile{

    protected PApplet p;
    public App app;

    /**
     * Size of a cell in pixels
     */
    public static final int CELLSIZE = 32; //8;
    /**
     * Height of a cell in pixels
     */
    public static final int CELLHEIGHT = 32;
    /**
     * Width of the board
     */
    public static int WIDTH = 864;
    /**
     * Height of the board
     */
    public static int HEIGHT = 640; 
    /**
     * FPS of the game
     */
    public static final int FPS = 30;


    protected float rx, ry, dx, dy; // Position of the projectile
    protected int[] color; // Color of the projectile which is equal to tank's color
    protected float angle; // Direction the turret is facing
    protected int power; //power of tank
    protected int wind; //wind external factor
    protected Tank owner; // the owner/tank who shot the projectile
    protected float speedProjectile; //speed of the projectile
    protected float gravity = (float) 0.12; // external factor gravity
    protected int explosionRadius = 30; // explosion radius
    protected boolean exploded = false; // check whether the projectile has hit something and exploded
    protected boolean clearOfOwner = false; // a shell cannot hit its owner until it has left the owner's tank
    protected int explosionFrame = 0; // frames of the explosion animation already drawn

    /** Damage dealt by a direct hit. It falls to 0 at the edge of the explosion. */
    public static final int MAX_DAMAGE = 60;
    /** How close the centre of the shell has to get to a tank to hit it. */
    public static final float SHELL_RADIUS = 3;
    /** How long the explosion stays on screen, in frames. */
    public static final int EXPLOSION_FRAMES = 10;
    /** How far past the crater the rim is rounded off, in pixels. */
    private static final int RIM = 8;
    
    /**
     * The constructor of the Projectile Class
     * @param rx, x coordinate of the projectile
     * @param ry, y coordinate of the projectile
     * @param angle, angle at which the projectile will be shot out from (corresponds with turret angle)
     * @param color, color of the projectile
     * @param power, power of the tank
     * @param wind, an external factor wind, which could affect the projectile's trajectory
     * @param owner, the owner/tank who shot the projectile
     */
    public Projectile(float rx, float ry, float angle, int[] color, int power, int wind, Tank owner) {
        this.rx = rx;
        this.ry = ry;
        this.color = color;
        this.angle = angle;
        this.power = power;
        this.wind = wind;
        this.owner = owner;
        this.speedProjectile = (float) 1 + (float) (0.08 * power);
        this.dx = (float) Math.cos(-angle) * (float) speedProjectile;
        this.dy = (float) Math.sin(-angle) * (float) speedProjectile;
    }

    /**
     * Draws the projectile, or its explosion once it has hit something
     * @param p, App.java
     */
    public void drawProjectile(App p) {
        if (exploded) {
            explosionFrame++;
            int radius = Math.min(explosionRadius, explosionRadius * explosionFrame * 2 / EXPLOSION_FRAMES);
            drawExplosion(p, (int) rx, (int) ry, radius);
        } else {
            p.fill(color[0], color[1], color[2]);
            p.ellipse(rx, ry, 10, 10);
        }
    }

    /**
     * Moves the projectile by one frame. The path is checked one pixel at a time, so a fast
     * shell cannot skip over a tank or a thin piece of terrain.
     * @return true if the projectile hit terrain or a tank. The caller then calls explode() once.
     */
    public boolean advance() {
        dy -= gravity;
        dx += wind * 0.001;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
        for (int i = 0; i < steps; i++) {
            rx += dx / steps;
            ry -= dy / steps;
            if (checkCollisionWithTerrain(rx, ry) || checkCollisionWithTank()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Detect whether the projectile is touching a tank
     * @return true if it is touching a tank that it is allowed to hit
     */
    public boolean checkCollisionWithTank() {
        if (!clearOfOwner && (owner == null || owner.distanceTo(rx, ry) > SHELL_RADIUS)) {
            clearOfOwner = true;
        }
        for (Tank tank : App.tanks) {
            if ((tank != owner || clearOfOwner) && tank.distanceTo(rx, ry) <= SHELL_RADIUS) {
                return true;
            }
        }
        return false;
    }

    /** @return true once the explosion has been on screen for long enough */
    public boolean isFinished() {
        return explosionFrame >= EXPLOSION_FRAMES;
    }

    /**
     * Detect whether the projectile has collide with terrain
     * @param rx, x coordinate of projectile
     * @param ry, y coordinate of projectile
     * @return true if projectile collided with terrain, otherwise false
     */
    public boolean checkCollisionWithTerrain(float rx, float ry) {
        int newX = Math.round(rx);
        int newY = Math.round(ry);
        boolean status = newX >= 0 && newX < App.layoutScaled[0].length && 
        newY >= 0 && newY < App.layoutScaled.length && App.layoutScaled[newY][newX] == 'X'; 
        return status;
    }
    
    /**
     * Animate explosion
     * @param p, App.java
     * @param rx, projectile x coordinate
     * @param ry, projectile y coordinate
     * @param explosionRadius, explosion radius
     */
    public void drawExplosion(App p, int rx, int ry, int explosionRadius) {
        // Largest circle first, so that the smaller ones stay visible on top of it
        p.fill(255, 0, 0); //red
        p.ellipse(rx, ry, explosionRadius * 2, explosionRadius * 2);

        p.fill(255, 165, 0); //orange
        p.ellipse(rx, ry, explosionRadius, explosionRadius);

        p.fill(255, 255, 0); //yellow
        p.ellipse(rx, ry, explosionRadius * 0.4f, explosionRadius * 0.4f);
    }

    /**
     * Handles damage to tanks due to projectile explosion
     */
    public void damage() {
        for (Tank tank : App.tanks) {
            float distance = tank.distanceTo(rx, ry);

            if (distance <= explosionRadius) {
                float damage = MAX_DAMAGE * (1 - distance / explosionRadius);
                int newHealth = Math.max(0, tank.getTankHealth() - (int) damage);
                int actualDamage = tank.getTankHealth() - newHealth;
                tank.setTankHealth(newHealth);

                if (this.owner != tank) {
                    this.owner.addScore(actualDamage);
                }
                tank.fallExplosion();
            }
        }
    }
    
    /**
     * Digs a round crater, lets the terrain above it drop, and rounds off the rim
     */
    public void destroyTerrain() {
        char[][] map = App.layoutScaled;
        int width = map[0].length;
        int centreX = Math.round(rx);
        int centreY = Math.round(ry);

        // Remove a circle. No randomness here: every column drops on its own, so random
        // gaps along the edge turn into spikes on the surface.
        for (int x = Math.max(0, centreX - explosionRadius); x <= Math.min(width - 1, centreX + explosionRadius); x++) {
            int dx = x - centreX;
            int half = (int) Math.round(Math.sqrt(explosionRadius * explosionRadius - dx * dx));
            for (int y = Math.max(0, centreY - half); y <= Math.min(map.length - 1, centreY + half); y++) {
                map[y][x] = ' ';
            }
            dropColumn(x);
        }

        roundRim(Math.max(0, centreX - explosionRadius - RIM), Math.min(width - 1, centreX + explosionRadius + RIM));
        handleTrees(0, width - 1, 0, map.length - 1);
    }

    /**
     * Lets everything in a column fall down until there are no gaps left
     */
    private void dropColumn(int x) {
        char[][] map = App.layoutScaled;
        int bottom = map.length - 1;
        for (int y = map.length - 1; y >= 0; y--) {
            char ch = map[y][x];
            if (ch != ' ') {
                map[y][x] = ' ';
                map[bottom--][x] = ch;
            }
        }
    }

    /**
     * Rounds off sharp edges by averaging the surface height over neighbouring columns.
     * It only ever removes terrain, so it cannot bury a tank.
     */
    private void roundRim(int minX, int maxX) {
        char[][] map = App.layoutScaled;
        int width = map[0].length;
        int reach = RIM / 2;
        int[] surface = new int[width];
        for (int x = Math.max(0, minX - reach); x <= Math.min(width - 1, maxX + reach); x++) {
            surface[x] = App.surfaceAt(x);
        }
        for (int x = minX; x <= maxX; x++) {
            int sum = 0;
            int count = 0;
            for (int i = Math.max(0, x - reach); i <= Math.min(width - 1, x + reach); i++) {
                sum += surface[i];
                count++;
            }
            for (int y = surface[x]; y < Math.min(map.length, sum / count); y++) {
                map[y][x] = ' ';
            }
        }
    }

    private void handleTrees(int minX, int maxX, int minY, int maxY) {
        for (int x = minX; x <= maxX; x++) {
            int groundY = -1;
            boolean hasTree = false;
            int treeY = -1;

            // Find highest tree and ground level in this column
            for (int y = 0; y < App.layoutScaled.length; y++) {
                if (App.layoutScaled[y][x] == 'T') {
                    hasTree = true;
                    treeY = y;
                }
                if (App.layoutScaled[y][x] == 'X') {
                    groundY = y;
                    break;
                }
            }

            // If there's a tree and ground, place tree on ground
            if (hasTree && groundY > 0) {
                App.layoutScaled[treeY][x] = ' ';
                App.layoutScaled[groundY - 1][x] = 'T';
            }
        }
    }

    /**
     * Check
     * @param rx, x coordinate of projectile
     * @param ry, y coordinate of projectile
     * @return true if tree is there, otherwise false
     */
    public boolean checkTree(int rx, int ry) {
        return App.layoutScaled[ry][rx] == 'T';
    }

    /**
     * Applies the explosion to tanks and terrain. Does nothing if it has already exploded.
     */
    public void explode() {
        if (exploded) {
            return;
        }
        exploded = true;
        damage();
        destroyTerrain();
    }

    public boolean isOutOfBounds() {
        return rx < 0 || rx > App.WIDTH || ry < 0 || ry > App.HEIGHT;
    }

}