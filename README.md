# Smart Spawner (Fabric, Minecraft 26.3)

Spawners stop spawning mobs and store the loot and XP instead.

- While a player is within 16 blocks, loot and XP build up (every 20 seconds, up to 45 stacks).
- Right-click with an empty hand: click an item to take it, or the bottle to collect XP.
- Breaking the spawner destroys whatever is stored.

Needs Fabric Loader and Fabric API. Install on the server (or in singleplayer); vanilla clients can join.

## Build

GitHub: push this folder's contents to a repository, open **Actions**, then download **Artifacts**.

Locally (JDK 25 and Gradle 9.9.4): `gradle build`, output in `build/libs/`.
