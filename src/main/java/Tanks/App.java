package Tanks;

import processing.core.PApplet;
import processing.core.PImage;
import processing.core.PConstants;
import processing.data.JSONArray;
import processing.data.JSONObject;
import processing.event.KeyEvent;
import processing.event.MouseEvent;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

import java.io.*;
import java.util.*;

public class App extends PApplet {

    public static App instance;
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
     * Size to resize image (small)
     */
    public static final int imageResizer = 20;
    /**
     * FPS of the game
     */
    public static final int FPS = 30;
    /**
     * Size to resize image (large)
     */
    public static final int imageSize = 48;
    /**
     * Width of a tree trunk in pixels
     */
    private static final int TRUNK_WIDTH = 4;
    /**
     * Variable to store config path
     */
    public String configPath;
    /**
     * Random object
     */
    public static Random random = new Random();

    //Resource images variables
    public PImage basicBackgroundImage;
    public PImage desertBackgroundImage;
    public PImage forestBackgroundImage;
    public PImage hillsBackgroundImage;
    public PImage snowBackgroundImage;
    public PImage fuelImage;
    public PImage parachuteImage;
    public PImage tree1;
    public PImage tree2;
    public PImage windLeft;
    public PImage windRight;
    //Config variables
    /**
     * Variable to store layout extracted from config file
     */
    public java.util.List<String> layouts = new ArrayList<>();
    /**
     * Variable to store background extracted from config file
     */
    public java.util.List<String> backgrounds = new ArrayList<>();
    /**
     * variable to store foreground-colour extracted from config file
     */
    public java.util.List<String> foregroundColors = new ArrayList<>();
    /**
     * variable to store trees extracted from config file
     */
    public java.util.List<String> trees = new ArrayList<>();
    /**
     * variable to store players extracted from config file
     */
    public HashMap<Character, int[]> players = new HashMap<>();
    //Terrain
    /**
     * variable to store the txt file that has been read 
     */
    public String[] layout;
    /**
     * variable to store the accordingly scaled Layout
     */
    public static char[][] layoutScaled;
    public static int scaledWidth;
    public static int scaledHeight;
    //Players
    /**
     * variable to store Tank players for tracking players on battlefield
     */
    public static java.util.List<Tank> tanks = new ArrayList<>(); // For tracking players on battlefield
    public static java.util.List<Tank> tanksCopy = new ArrayList<>(); // For tracking player scores
    public HashMap<Character, Integer> playerScores = new HashMap<>(); // Keeps player scores
    public static Tank currentTank;
    private boolean turnEnding = false; // The shot is over, but tanks may still be falling
    //Projectile
    /**
     * variable to store Projectile objects
     */
    public static java.util.List<Projectile> projectiles = new ArrayList<>();
    //Wind
    private int windRandom = random.nextInt(71) - 35;
    //Level and game
    public int currentLevelIndex = 0;
    public boolean isLevelOver = false;
    public boolean isGameOver = false;
    private boolean isTransitioning = false;
    private int transitionTimer = 0;
    private static final int TRANSITION_DELAY = 30; // 0.5 seconds at 60 FPS
    

    /**
     * Initialise the constructor of the App class.
     */
    public App() {
        this.configPath = "config.json";
        instance = this;
    }

    private PImage loadGameResource(String filename) {
        // First try: Load from the classpath using resource stream
        try {
            InputStream resourceStream = getClass().getClassLoader().getResourceAsStream("Tanks/" + filename);
            if (resourceStream != null) {
                byte[] bytes = resourceStream.readAllBytes();
                return loadImage(new ByteArrayInputStream(bytes), filename);
            }
        } catch (Exception e) {
            System.err.println("Failed to load from classpath: " + filename);
        }

        // Second try: Load from the application directory
        try {
            String appPath = System.getProperty("user.dir");
            String resourcePath = appPath + "/resources/Tanks/" + filename;
            File resourceFile = new File(resourcePath);
            if (resourceFile.exists()) {
                return loadImage(resourcePath);
            }
        } catch (Exception e) {
            System.err.println("Failed to load from app directory: " + filename);
        }

        // Third try: Load from relative path
        try {
            if (new File("resources/Tanks/" + filename).exists()) {
                return loadImage("resources/Tanks/" + filename);
            }
        } catch (Exception e) {
            System.err.println("Failed to load from relative path: " + filename);
        }

        System.err.println("Could not load resource: " + filename);
        return null;
    }

    private PImage loadImage(InputStream input, String filename) {
        try {
            BufferedImage buffImg = ImageIO.read(input);
            PImage img = new PImage(buffImg.getWidth(), buffImg.getHeight(), PConstants.ARGB);
            buffImg.getRGB(0, 0, img.width, img.height, img.pixels, 0, img.width);
            img.updatePixels();
            return img;
        } catch (Exception e) {
            System.err.println("Failed to process image: " + filename);
            return null;
        }
    }

    /**
     * Initialise the setting of the window size.
     */
	@Override
    public void settings() {
        size(WIDTH, HEIGHT);
    }

    /**
     * Load all resources such as images. Initialise the elements such as the player and map elements.
     */
	@Override
    public void setup() {
        frameRate(FPS);

        // Load Images from resources with error handling
        basicBackgroundImage = loadGameResource("basic.png");
        desertBackgroundImage = loadGameResource("desert.png");
        forestBackgroundImage = loadGameResource("forest.png");
        hillsBackgroundImage = loadGameResource("hills.png");
        snowBackgroundImage = loadGameResource("snow.png");
        fuelImage = loadGameResource("fuel.png");
        parachuteImage = loadGameResource("parachute.png");
        tree1 = loadGameResource("tree1.png");
        tree2 = loadGameResource("tree2.png");
        windRight = loadGameResource("wind.png");
        windLeft = loadGameResource("wind-1.png");

        // Only resize if images were loaded successfully
        if (fuelImage != null) fuelImage.resize(imageResizer, imageResizer);
        if (windLeft != null) windLeft.resize(imageSize, imageSize);
        if (windRight != null) windRight.resize(imageSize, imageSize);
        if (parachuteImage != null) parachuteImage.resize(CELLSIZE, CELLHEIGHT);

        // Load game configuration
        try {
            loadJSONObject(configPath);
            obtainConfig(configPath);
            buildTerrain(layouts.get(currentLevelIndex));
            putTree();
            initializeTanks();
            currentTank = tanks.get(0);
        } catch (Exception e) {
            System.err.println("Failed to load game configuration: " + e.getMessage());
            exit(); // Exit if critical resources can't be loaded
        }
    }

    private String[] loadGameFile(String filename) {
        try {
            // First try: Load from classpath
            InputStream resourceStream = getClass().getClassLoader().getResourceAsStream(filename);
            if (resourceStream != null) {
                return new BufferedReader(new InputStreamReader(resourceStream))
                        .lines()
                        .toArray(String[]::new);
            }

            // Second try: Load from application directory
            String appPath = System.getProperty("user.dir");
            File file = new File(appPath + "/resources/" + filename);
            if (file.exists()) {
                return loadStrings(file.getAbsolutePath());
            }

            // Third try: Load from relative path
            if (new File(filename).exists()) {
                return loadStrings(filename);
            }

            System.err.println("Could not load file: " + filename);
            return new String[0];
        } catch (Exception e) {
            System.err.println("Error loading file " + filename + ": " + e.getMessage());
            return new String[0];
        }
    }
    
    /**
     * Given a json file which contains information of the 
     * levels (layout, background, foreground-colour, trees) and players of the game,
     * it will retrieve the information and store them in the given variables.
     * @param configPath, Path to the config json file
     */
    public void obtainConfig(String configPath) { 
        JSONObject config = loadJSONObject(configPath);
        
        //levels Object 
        JSONArray levels = config.getJSONArray("levels");
        
        for (int i = 0; i < levels.size(); i++) {
            //Get Layout
            JSONObject currentLevel = levels.getJSONObject(i);
            String currentLayout = currentLevel.getString("layout");
            layouts.add(currentLayout);
            //Get Background
            String currentBackground = currentLevel.getString("background");
            backgrounds.add(currentBackground);
            //Get ForegroundColor
            String currentForegroundColor = currentLevel.getString("foreground-colour");
            foregroundColors.add(currentForegroundColor);
            //Get Trees
            if (currentLevel.hasKey("trees")) {
                String currentTree = currentLevel.getString("trees");
                trees.add(currentTree);
            } else {
                trees.add(null);
            }
        }
        // players object
        JSONObject allPlayerColors = config.getJSONObject("player_colours");
        for (Object objectedKey : allPlayerColors.keys()) {
            String key = (String) objectedKey;
            String current = allPlayerColors.getString(key);
            int[] rgb;
            if (current.equals("random")) {
                rgb = new int[]{(int) random(256), (int) random(256), (int) random(256)};
            }  else {
                rgb = PApplet.parseInt(split(current, ','));
            }
            players.put(key.charAt(0), rgb);
        }
    }

    
    /**
     * Given a txt file which contains the characters representing 
     * elements of the terrain, it loads the txt file 
     * and creates an upsized version of the terrain 
     * @param layoutFile, the path to the txt layout file
     */
    public void loadLevel(String layoutFile) {
        layout = loadGameFile(layoutFile); // Retrieves the level.txt file into an array

        int width = 0;
        for (String line : layout) {
            if (line.length() > width) {
                width = line.length();
            }
        }

        scaledWidth = width * CELLSIZE;
        // The terrain has to reach the bottom of the window. Otherwise a deep crater opens a
        // sheer hole to the bottom of the screen.
        scaledHeight = Math.max(HEIGHT, layout.length * CELLHEIGHT);

        layoutScaled = new char[scaledHeight][scaledWidth]; // Create a new scaled terrain array

        // fills every pixel in 'layoutScaled' to be ' '
        for (char[] row : layoutScaled) {
            Arrays.fill(row, ' ');
        }

        // fills the scaled terrain array with 'X' based on the positions of 'X' in the original txt file
        for (int x = 0; x < layout.length; x++) {
            for (int y = 0; y < layout[x].length(); y++) {
                if (layout[x].charAt(y) == 'X') {
                    for (int i = x * CELLSIZE; i < layoutScaled.length; i++) {
                        for (int j = y * CELLHEIGHT; j < y * CELLHEIGHT + CELLHEIGHT; j++) {
                            layoutScaled[i][j] = 'X';
                        }
                    }
                }
            }
        }
    }

    /**
     * Loads a level and turns its blocks into hills
     */
    public void buildTerrain(String layoutFile) {
        loadLevel(layoutFile);
        smoothing(layoutScaled);
        smoothing(layoutScaled);
        // smoothing() cannot reach the last 31 columns, which are off screen. Level them with
        // the last smooth column, or their raw blocks would slide into view.
        for (int x = scaledWidth - 31; x < scaledWidth; x++) {
            for (int y = 0; y < scaledHeight; y++) {
                layoutScaled[y][x] = layoutScaled[y][scaledWidth - 32];
            }
        }
    }

    /**
     * Finds the surface of the terrain in a column
     * @return the row of the highest terrain pixel, or the height of the map if there is none
     */
    public static int surfaceAt(int x) {
        for (int y = 0; y < layoutScaled.length; y++) {
            if (layoutScaled[y][x] == 'X') {
                return y;
            }
        }
        return layoutScaled.length;
    }

    /**
     * Given an unsmoothed version of the terrain, by moving average, the method smoothes the terrain
     * by iterating through each column pixel of the unsmoothed array and counts the average height
     * of the next 32 pixels. The average height of that iteration is then assigned to that column.
     * The final smoothed array is then copied to the original array.
     * @param unsmoothed, the unsmoothed layout that needs to be smoothed. The unsmoothed layout contains
     * 'X' in certain positions which indicates the terrain
     */
    public void smoothing(char[][] unsmoothed) {
        char[][] smoothed = new char[scaledHeight][scaledWidth];
        for (char[] row : smoothed) {
            Arrays.fill(row, ' ');
        }
    
        for (int y = 0; y + 31 < unsmoothed[0].length; y++) { // Moving average
            int sum = 0;
            for (int count = 0; count < 32; count++) {
                int x = 0;
                while (x < unsmoothed.length && unsmoothed[x][y + count] != 'X') {
                    x++;
                }
                sum += x;
            }
            int average = sum / 32;
            smoothed[average][y] = 'X';
            for (int a = average; a < smoothed.length; a++) { // Fills bottom of X
                smoothed[a][y] = 'X';
            }
        }
        for (int i = 0; i < smoothed.length; i++) { // Copy
            for (int j = 0; j + 31 < smoothed[i].length; j++) {
                unsmoothed[i][j] = smoothed[i][j];
            }
        }
    }
    

    /**
     * Puts the element 'T' and the players into the scaled layout 
     */
    public void putTree() {
        String layout[] = loadGameFile(layouts.get(currentLevelIndex));
        for (int x = 0; x < layout.length; x++) {
            for (int y = 0; y < layout[x].length(); y++) {
                char ch = layout[x].charAt(y);
                if (ch == 'T') {
                    Random random = new Random();
                    int tree_random = random.nextInt(CELLSIZE);
                    
                    int tree_height = 0;
                    for (int i = 0; i < scaledHeight; i++) {
                        if (layoutScaled[i][CELLHEIGHT * y + tree_random] == 'X') {
                            tree_height = i;
                            break;
                        }
                    }
                    layoutScaled[tree_height - 1][CELLHEIGHT * y + tree_random] = 'T';
                }
                else if (ch != ' ' && ch != 'X') {
                    int tank_height = 0;
                    for (int i = 0; i < scaledHeight; i++) {
                        if (layoutScaled[i][CELLHEIGHT * y] == 'X') {
                            tank_height = i;
                            break;
                        }
                    }
                    layoutScaled[tank_height - 1][CELLHEIGHT * y] = ch;
                }
            }
        }
    }

    /**
     * Draws out the terrain
     */
    public void drawTerrain() {
        drawTrees(); // Behind the ground, which hides the part of the trunk that is below the slope

        int[] rgb = PApplet.parseInt(split(foregroundColors.get(currentLevelIndex), ','));
        noStroke();
        fill(rgb[0], rgb[1], rgb[2]);
        for (int x = 0; x < scaledWidth; x++) {
            int surface = surfaceAt(x);
            if (surface < HEIGHT) {
                rect(x, surface, 1, HEIGHT - surface);
            }
        }
    }

    /**
     * Draws the trees, with the whole trunk standing in the ground
     */
    private void drawTrees() {
        String name = trees.get(currentLevelIndex);
        PImage tree = "tree1.png".equals(name) ? tree1 : "tree2.png".equals(name) ? tree2 : null;
        if (tree == null) {
            return;
        }
        for (int x = 0; x < scaledWidth; x++) {
            int surface = surfaceAt(x);
            if (surface > 0 && surface < scaledHeight && layoutScaled[surface - 1][x] == 'T') {
                int base = surface;
                for (int i = Math.max(0, x - TRUNK_WIDTH / 2); i <= Math.min(scaledWidth - 1, x + TRUNK_WIDTH / 2); i++) {
                    base = Math.max(base, surfaceAt(i)); // The downhill side of the trunk
                }
                image(tree, x - CELLSIZE / 2, base + 1 - CELLHEIGHT, CELLSIZE, CELLHEIGHT);
            }
        }
    }

    
    /**
     * Initializes the tanks to create new tank objects and add them to a list.
     */
    public void initializeTanks() {
        // Store previous scores before clearing tanks
        Map<Character, Integer> previousScores = new HashMap<>();
        for (Tank tank : tanks) {
            previousScores.put(tank.getName(), tank.getScore());
        }

        tanks.clear();
        tanksCopy.clear(); // Clear and rebuild tanksCopy too

        for (int x = 0; x < layoutScaled.length; x++) {
            for (int y = 0; y < layoutScaled[x].length; y++) {
                char ch = layoutScaled[x][y];
                if (ch != ' ' && players.containsKey(ch)) {
                    int[] currentColor = players.get(ch);
                    Tank object = new Tank(y, x - CELLSIZE, currentColor, ch);

                    // Restore previous score if it exists
                    if (previousScores.containsKey(ch)) {
                        object.setScore(previousScores.get(ch));
                    }

                    tanks.add(object);
                    tanksCopy.add(object);
                    if (!playerScores.containsKey(ch)) {
                        playerScores.put(ch, 0);
                    }
                }
            }
        }

        // Sort the tanks in order
        Collections.sort(tanks, new Comparator<Tank>() {
            public int compare(Tank firstTank, Tank secondTank) {
                int comparator = Character.compare(firstTank.getName(), secondTank.getName());
                if (comparator == 0) {
                    return Integer.compare(firstTank.getName(), secondTank.getName());
                } else {
                    return comparator;
                }
            }
        });
        Collections.sort(tanksCopy, new Comparator<Tank>() {
            public int compare(Tank firstTank, Tank secondTank) {
                int comparator = Character.compare(firstTank.getName(), secondTank.getName());
                if (comparator == 0) {
                    return Integer.compare(firstTank.getName(), secondTank.getName());
                } else {
                    return comparator;
                }
            }
        });
    }
    
    
    /**
     * Draws out the tanks in the terrain.
     */
    public void drawTank() {
        for (Tank tank : tanks) {
            tank.display(this);
            if (tank.parachuteDeployed) {
                image(parachuteImage, tank.x - 12, tank.y - 10);
            }
        }
    }

    /**
     * Draws out the projectile in the terrain.
     */
    public void drawProjectile() {
        Iterator<Projectile> iterator = projectiles.iterator();
        while (iterator.hasNext()) {
            Projectile projectile = iterator.next();
            if (!projectile.exploded && projectile.advance()) {
                projectile.explode();
            }
            projectile.drawProjectile(this);
            if (projectile.isFinished() || (!projectile.exploded && projectile.isOutOfBounds())) {
                iterator.remove();
                endShot();
            }
        }
    }

    /**
     * Marks the current shot as over. The turn changes once nothing is moving any more.
     */
    void endShot() {
        turnEnding = true;
    }

    /**
     * Ends the turn once the shot is over and every tank has stopped falling, so that damage
     * from the fall counts before the next player is picked.
     */
    public void updateTurn() {
        if (tanks.isEmpty()) {
            return; // Everyone died in the same turn, so the level is over
        }
        if (projectiles.isEmpty() && (currentTank.getTankHealth() <= 0 || currentTank.isOutOfBounds())) {
            turnEnding = true; // For example, the player drove into a hole
        }
        if (!turnEnding || !projectiles.isEmpty()) {
            return;
        }
        for (Tank tank : tanks) {
            if (!tank.isSettled()) {
                return;
            }
        }
        turnEnding = false;
        nextTurn();
        windRandom = random.nextInt(71) - 35;
    }

    /**
     * Removes dead tanks and gives the turn to the next living tank after the current one
     */
    public void nextTurn() {
        if (isDead(currentTank)) {
            currentTank.setScore(0); // Reset score if tank kills itself
        }

        // Pick the next player before removing anyone, because removal shifts the list
        int current = tanks.indexOf(currentTank);
        for (int i = 1; i <= tanks.size(); i++) {
            Tank next = tanks.get((current + i) % tanks.size());
            if (!isDead(next)) {
                currentTank = next;
                break;
            }
        }
        tanks.removeIf(App::isDead); // tanksCopy keeps the same tanks for the final scores
    }

    private static boolean isDead(Tank tank) {
        return tank.getTankHealth() <= 0 || tank.isOutOfBounds();
    }

    /**
     * Given a background, we place that background as the background of the terrain
     * @param background, The filename of the background
     */
    public void putBackground(String background) {
        try {
            PImage backgroundImage = loadGameResource(background);
            if (backgroundImage != null) {
                background(backgroundImage);
            } else {
                // Fallback to a solid color if the image can't be loaded
                background(200);
            }
        } catch (Exception e) {
            background(200);
        }
    }

    /**
     * Receive key pressed signal from the keyboard.
     */
	@Override
    public void keyPressed(KeyEvent event){
        // Ignore key presses during transitions, when game is over, or when projectile is active
        if (isTransitioning || isGameOver || turnEnding || !projectiles.isEmpty()) {
            return;
        }

        int key = event.getKeyCode();
        
        if (key == UP) {
            currentTank.turnTurretLeft((float) 0.05);
            //turret moves left +3 rad /s
        }
        else if (key == DOWN) {
            currentTank.turnTurretRight((float) 0.05);
            //Turret moves right - 3 rad /s
        }
        else if (key == LEFT) {
            currentTank.moveLeft();
            //tank moves to left - 60 pixels /sec
        }
        else if (key == RIGHT) {
            currentTank.moveRight();
            //tank moves to right + 60 pixels / sec
        }
        else if (key == 'w' || key == 'W') {
            //Increase turret power + 36 units / sec
            currentTank.increasePower(1);
        }
        else if (key == 's' || key == 'S') {
            currentTank.decreasePower(1);
            //Decrease turret power - 36 units / sec
        }
        else if (key == 32) { // Spacebar key
            currentTank.fireProjectile(windRandom);
        }
        else if (key == 'r' || key == 'R') {
            currentTank.repair();
            //Repair tank by 20 health cost 20 pts
        }
        else if (key == 'f' || key == 'F') {
            currentTank.refuel();
            //Add fuel by 200 cost 10 pts
        }
        else if (key == 'p'|| key == 'P') {
            currentTank.addParachute();
        }
    }

    /**
     * Displays HUD elements 
     */
    private void displayHUD() {
        fill(0);
        textSize(18);
        // Player Turn
        // currentTank = tanks.get(0);
        Character currentPlayerName = currentTank.getName();
        String currentPlayerNameString = Character.toString(currentPlayerName);
        String currentPlayer = "Player " + currentPlayerNameString + "'s turn";
        text(currentPlayer, 20, 26);

        // Health Bar
        fill(0);
        float currentHealth = Math.max(0, (float) currentTank.getTankHealth());
        text("Health:", 320, 26);

        float maxHealth = 100;
        float healthWidth = 200 * (currentHealth/maxHealth); // How much health is left to fill the colored bar

        // Power
        int currentPower = currentTank.getTankPower();
        text("Power:", 320, 55); // Power Text
        text(currentPower, 385, 55); // Power Number

        // Wind 
        if (windRandom >= 0) {
            image(windRight, 740, 10);
            text((int) windRandom, 795, 44); 
        }
        else if (windRandom < 0) {
            image(windLeft, 740, 10);
            text((int) windRandom, 795, 44); 
        }

        // Fuel
        image(fuelImage, 165, 10);
        int currentFuel = currentTank.getTankFuel();
        fill(0);
        text(currentFuel, 190, 26);

        // Parachutes
        int currentParachute = currentTank.getTankParachute();
        image(parachuteImage, 160, 40);
        fill(0);
        text(currentParachute, 190, 62);

        fill(0, 0, 255); // Blue HP bar
        rect(385, 12, healthWidth, 14); // HP bar based on current HP

        noFill();
        stroke(128); // Gray Border
        strokeWeight(4); // Thickness
        rect(385, 12, -3 + currentPower * 2, 14); // First half of the Border

        stroke(255, 0, 0); // Red
        strokeWeight(3); // Thickness
        line(385 + currentPower * 2, 8, 385 + currentPower * 2, 12 + 20); // Line in the middle of the HP bar

        noFill();
        stroke(0); // Black Border
        strokeWeight(4); // Thickness
        rect(387 + currentPower * 2, 12, 197 - currentPower * 2, 14); // Second half of the Border

        fill(0);
        noStroke();
        text((int) currentHealth, 590, 26); // Display health number
    }

    /**
     * Display Scoreboard
     */
    private void displayScoreboard() {
        textSize(16);
        int startX = 700;
        int startY = 70;

        pushStyle(); // Save all current things that have been drawn

        // Scores
        noFill();
        stroke(0); // Black Border
        strokeWeight(3); // Thickness
        rect(startX, startY, 150, 20);
        fill(0);
        text("Scores:", startX + 8, startY + 16);

        // Player Scores Border
        noFill();
        stroke(0); // Black Border
        strokeWeight(3); // Thickness
        rect(startX, startY + 20, 150, 100);

        int changeY = 0;
        Set<Character> displayedPlayers = new HashSet<>();

        for (Tank currentTank : tanksCopy) {
            if (!displayedPlayers.contains(currentTank.getName())) {
                displayedPlayers.add(currentTank.getName());

                // Find matching tank in active tanks list to get current score
                int currentScore = 0;
                for (Tank activeTank : tanks) {
                    if (activeTank.getName() == currentTank.getName()) {
                        currentScore = activeTank.getScore();
                        break;
                    }
                }

                Character currentPlayerName = currentTank.getName();
                String currentPlayerNameString = Character.toString(currentPlayerName);
                String currentPlayer = "Player " + currentPlayerNameString;

                fill(currentTank.color[0], currentTank.color[1], currentTank.color[2]);
                text(currentPlayer, startX + 5, startY + 40 + changeY);
                text(currentScore, startX + 115, startY + 40 + changeY);
                changeY += 25;
            }
        }

        popStyle(); // Restore all things that have been drawn
    }

    /**
     * Draw final scoreboard when the game ends
     */
    public void drawGameOver() {
        if (isGameOver) {
            background(0, 150);
            fill(255);
            textAlign(CENTER);
            textSize(32);

            // Sort tanks by score
            java.util.List<Tank> sortedTanks = new ArrayList<>(tanksCopy);
            Collections.sort(sortedTanks, (t1, t2) -> Integer.compare(t2.getScore(), t1.getScore()));

            // Check for tie (if highest score appears multiple times)
            int highestScore = sortedTanks.get(0).getScore();
            java.util.List<Tank> winners = sortedTanks.stream()
                .filter(t -> t.getScore() == highestScore)
                .collect(java.util.stream.Collectors.toList());

            // Display winner(s)
            if (winners.size() == 1) {
                String message = "Player " + winners.get(0).getName() + " wins!";
                text(message, WIDTH/2, HEIGHT/2 - 100);
            } else {
                String tieMessage = "Tie between Players ";
                for (int i = 0; i < winners.size(); i++) {
                    tieMessage += winners.get(i).getName();
                    if (i < winners.size() - 1) {
                        tieMessage += " & ";
                    }
                }
                text(tieMessage, WIDTH/2, HEIGHT/2 - 100);
            }

            // Display final scoreboard
            textSize(24);
            text("Final Scores:", WIDTH/2, HEIGHT/2 - 40);
            
            int yOffset = 0;
            for (Tank tank : sortedTanks) {
                fill(tank.getColor()[0], tank.getColor()[1], tank.getColor()[2]);
                String scoreText = String.format("Player %c: %d", tank.getName(), tank.getScore());
                text(scoreText, WIDTH/2, HEIGHT/2 + yOffset);
                yOffset += 30;
            }
        }
    }

    /**
     * Check whether the current level has ended
     */
    public void checkLevelEnd() {
        // Dead tanks are only removed when the turn ends
        if (tanks.size() <= 1) {
            isLevelOver = true;
        }
    }
 
    /**
     * Move to the next level
     */
    public void changeLevel() {
        if (isLevelOver) {
            if (!isTransitioning) {
                // Start transition only if there are no active projectiles
                if (projectiles.isEmpty()) {
                    isTransitioning = true;
                    transitionTimer = TRANSITION_DELAY;
                }
            } else {
                // Count down the transition timer
                if (transitionTimer > 0) {
                    transitionTimer--;
                    return;
                }

                // Proceed with level change after delay
                if (tanks.size() <= 1) {
                    currentLevelIndex++;
                    if (currentLevelIndex < layouts.size()) {
                        buildTerrain(layouts.get(currentLevelIndex));
                        putTree();
                        initializeTanks();
                        for (Tank tank : tanks) {
                            tank.resetStats();
                        }
                        currentTank = tanks.get(0);
                        isLevelOver = false;
                        isTransitioning = false;
                    } else {
                        isGameOver = true;
                    }
                }
            }
        }
    }

    /**
     * Restart the game and re-initializes everything
     */
    public void restartGame() {
        currentLevelIndex = 0;
        isGameOver = false;
        isLevelOver = false;
        tanks.clear();
        buildTerrain(layouts.get(currentLevelIndex));
        putTree();
        initializeTanks();
        for (Tank tank : tanks) {
            tank.resetStats();
        }
        currentTank = tanks.get(0);
    }



    /**
     * Draw all elements in the game by current frame.
     */
	@Override
    public void draw() {
        if (!isGameOver) {
            putBackground(backgrounds.get(currentLevelIndex));
            drawTerrain();
            drawTank();
            drawProjectile();
            updateTurn();

            displayHUD();

            displayScoreboard();

            checkLevelEnd(); //Check level end
            changeLevel(); // Called when level is ended
            drawGameOver();
        }
    }



    public static void main(String[] args) {
        PApplet.main("Tanks.App");
    }

}
