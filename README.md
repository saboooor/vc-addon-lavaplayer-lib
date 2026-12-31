![](https://i.imgur.com/Z5S9yGW.png)

<div>
    <a href="https://modrinth.com/mod/plasmo-voice">Plasmo Voice</a>
    <span> | </span>
    <a href="https://modrinth.com/mod/vc-addon-lavaplayer-lib">Modrinth</a>
    <span> | </span>
    <a href="https://www.spigotmc.org/resources/plasmo-voice-server.91064/">Spigot</a>
    <span> | </span>
    <a href="https://github.com/plasmoapp/vc-addon-lavaplayer-lib/">GitHub</a>
    <span> | </span>
    <a href="https://discord.com/invite/uueEqzwCJJ">Discord</a>
     <span> | </span>
    <a href="https://www.patreon.com/plasmomc">Patreon</a>
</div>

# vc-addon-lavaplayer-lib

Add-on bundled with [LavaPlayer fork](https://github.com/lavalink-devs/lavaplayer) library required for some Plasmo Voice add-ons.

## Installation

1. Download the add-on from [Modrinth](https://modrinth.com/mod/vc-addon-lavaplayer-lib)
2. Install the add-on:
   - For Paper, install the library in `~/plugins`.
   - For Fabric or Forge, install the library in `~/mods`.
3. Restart the server

On Bukkit-compatible servers, the library registers with Plasmo Voice if it is enabled when the library starts. Otherwise the library runs in standalone mode. Fabric and Forge still require Plasmo Voice.

The Bukkit entry point targets Java 11. LavaSrc features that use the bundled `dev.schlaubi.lyrics` classes require Java 17 or newer.

## Adding to the project (For developers)
### Kotlin DSL
```kotlin
repositories {
    maven("https://repo.plo.su")
}

dependencies {
    compileOnly("su.plo:vc-addon-lavaplayer-lib:1.0.7")
}
```
### Groovy DSL
```groovy
repositories {
    maven { url 'https://repo.plo.su/' }
}

dependencies {
    compileOnly 'su.plo:vc-addon-lavaplayer-lib:1.0.7'
}
```

## Using with universal addons
### Kotlin
```kotlin
@Addon(
    ...
    dependencies = [
        Dependency(id = "vc-addon-lavaplayer-lib")
    ]
)
```
### Java
```java
@Addon(
    ...
    dependencies = {
        @Dependency(id = "vc-addon-lavaplayer-lib")
    }
)
```
## Using with Bukkit plugins
Add `vc-addon-lavaplayer-lib` to `plugin.yml` `depend`:
```yaml
depend:
  - vc-addon-lavaplayer-lib
```

## Offline checks

With the Gradle distribution, Java 11 toolchain and build dependencies cached, run `./gradlew --offline test`. The tests load the shaded JAR with small Bukkit and Plasmo Voice fixtures and inspect its contents. They require no game server or media.
