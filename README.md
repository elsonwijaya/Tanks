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


## Install and Play
Download the file for your computer from the [latest release](https://github.com/elsonwijaya/Tanks/releases/latest). You don't need Java.

| Computer | File ending in |
| --- | --- |
| Windows 10/11 | `-windows.exe` |
| Mac with an M-series chip | `-mac-apple-silicon.dmg` |
| Mac with an Intel chip | `-mac-intel.dmg` |
| Ubuntu 22.04 or later | `-linux.deb` |

The installers aren't signed, so your computer warns you the first time:
- **Windows**: click **More info**, then **Run anyway**.
- **Mac**: drag Tanks to Applications and open it once. When it's blocked, go to **System Settings > Privacy & Security** and click **Open Anyway**.

## Run from Source
You need [JDK 21](https://adoptium.net/). In the project folder:
```sh
./gradlew run        # play (on Windows: .\gradlew run)
./gradlew installer  # build an installer for the OS you're on, in build/package/installer
```
Building the installer also needs [WiX 3.14](https://github.com/wixtoolset/wix3/releases) on Windows, or `fakeroot` on Linux.

### Release a new version
1. Change `appVersion` in `gradle.properties` and merge it.
2. Tag that commit with the same version and push the tag: `git tag v1.0.0 && git push origin v1.0.0`.

GitHub Actions then builds and tests all four installers and publishes them as a release.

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

