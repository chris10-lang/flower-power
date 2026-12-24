# XRay Hub (Fabric, Minecraft 1.21.11)

This is source code. It has not been compiled or tested in game. Build it into a .jar first.

## Build in the browser (nothing to install)
1. Make a free GitHub account and a new repository.
2. Unzip this download and upload everything inside the xrayhub folder, including the .github folder
   (it is hidden on Mac: press Cmd+Shift+. in Finder).
3. Open the Actions tab, wait for "Build mod", then download "flower-power-jar" from the finished run.
4. Unzip it. Use flower-power-1.0.0.jar (not a "sources" jar).

## Or build on your computer
Install JDK 21 and Gradle 9.2.1, then run `gradle build` in this folder. The jar is in build/libs.

## Install
1. Install Fabric Loader for 1.21.11.
2. Put Fabric API (1.21.11) and flower-power-1.0.0.jar in your mods folder.
3. Remove Sodium (and mods that need it): it replaces the chunk renderer this mod hooks into.

## Controls
- Right Shift: mod menu (double-click a mod for its options)
- X: X-ray on/off
Both can be rebound under Options > Controls.

## Adding more mods to the menu
    ModRegistry.register("My Mod", "What it does", parent -> new MyOptionsScreen(parent));

## Limits
- Water or lava next to a hidden block may have missing sides.
- Servers that use anti-X-ray send fake or hidden ores, and most servers ban X-ray.
