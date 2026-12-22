# Tanks Artillery Game

## About the Game
Tanks is a turn-based artillery game inspired by classics like Worms. Players control tanks on destructible terrain, taking turns to move, aim, and fire projectiles at opponents. The last tank standing wins the round, and scores are tracked across multiple levels.

## Features
- Locally played turn-based tank combat for 4 players
- Destructible terrain and obstacles
- Multiple levels with different backgrounds and layouts
- Wind and gravity affecting projectile trajectories
- Power-ups like parachutes and fuel
- Scoreboard and multi-level progression


## Download and Play
Download the file for your computer from the [latest release](https://github.com/elsonwijaya/Tanks/releases/latest). There's nothing to install, and you don't need Java.

| Computer | File ending in | How to start |
| --- | --- | --- |
| Windows 10/11 | `-windows.zip` | Right-click it, choose **Extract All**, then open `Tanks.exe` in the `Tanks` folder |
| Mac with an M-series chip | `-mac-apple-silicon.zip` | Double-click it, then open **Tanks** |
| Mac with an Intel chip | `-mac-intel.zip` | Double-click it, then open **Tanks** |
| Linux (64-bit Intel/AMD) | `-linux.tar.gz` | Extract it, then run `Tanks/bin/Tanks` |

On Windows, extract the zip before you play and keep the files in the folder together. The game can't start from inside the zip.

The game isn't signed, so your computer warns you the first time:
- **Windows**: click **More info**, then **Run anyway**.
- **Mac**: when it's blocked, go to **System Settings > Privacy & Security** and click **Open Anyway**.

## Run from Source
You need [JDK 21](https://adoptium.net/). In the project folder:
```sh
./gradlew run       # play (on Windows: .\gradlew run)
./gradlew appImage  # build the runnable folder for the OS you're on, in build/package
```

### Release a new version
1. Change `appVersion` in `gradle.properties` and merge it.
2. Tag that commit with the same version and push the tag: `git tag v1.0.0 && git push origin v1.0.0`.

GitHub Actions then builds and tests all four downloads and publishes them as a release.

## Gameplay
- Each player controls a tank, taking turns to move, aim, and fire.
- Adjust your turret angle and power to hit enemy tanks.
- Wind and gravity affect projectile paths.
- Destroy terrain and opponents to win the round.
- Progress through multiple levels with different layouts and backgrounds.

## Controls
- **Arrow keys**: Move tank (left/right), adjust turret angle (up/down)
- **Spacebar**: Fire projectile
- **W/S**: Increase/decrease shot power
- **F**: Refuel (200 Fuel for 10 points)
- **P**: Buy 1 parachute for 15 points

