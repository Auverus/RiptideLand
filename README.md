# RiptideLand Plugin

A Minecraft 1.16.5 Spigot/Paper plugin that allows players to use Riptide enchanted tridents on land, not just in water or rain.

## Features

- Enables Riptide tridents to work anywhere, even on dry land
- No permissions required - works for all players
- Uses weather manipulation to trick the game into allowing Riptide
- Players see clear weather (client-side) while server thinks it's raining
- Automatic cleanup to restore normal weather conditions

## How It Works

The plugin temporarily sets the world weather to rain when a player tries to use a Riptide trident on land. All players in that world have their client-side weather set to clear, so they don't actually see rain. Once the riptide is used (or after a brief timeout), the fake rain is removed.

This approach is based on community research showing that Riptide checks `isInWaterOrRain()`, and we can satisfy the rain condition without affecting gameplay visually.

## Installation

1. **Build the plugin:**
   ```bash
   mvn clean package
   ```
   This creates `RiptideLand-1.0.0.jar` in the `target/` directory.

2. **Install on your server:**
   - Copy the JAR file to your server's `plugins/` folder
   - Restart your server or use a plugin manager to load it

3. **Verify installation:**
   - Check your server console for: `RiptideLand plugin enabled!`

## Requirements

- Minecraft 1.16.5
- Spigot or Paper server
- Java 8 or higher

## Usage

Simply right-click with a Riptide enchanted trident anywhere, even on land. The plugin will automatically enable the ability to boost yourself forward.

**Note:** You still need to be holding a Riptide trident and have it properly enchanted. The plugin doesn't give you tridents or add the enchantment.

## Known Limitations

- There's a very brief moment where the server weather is set to rain (not visible to players)
- Multiple players using Riptide simultaneously in the same world is handled, but may cause slight delays in weather restoration
- The first click may occasionally require a second click due to timing (inherent to this method)

## Building from Source

```bash
git clone <your-repo>
cd RiptideLand
mvn clean package
```

## Credits

Based on research and discussion from the Spigot community, particularly the weather manipulation technique to enable Riptide on land.

## License

Feel free to use and modify as needed for your server.
