# ChiyoMixin

ChiyoMixin is a Minecraft server software based on **[Chiyogami](https://github.com/bea4dev/Chiyogami)**,
a multithreaded fork of Paper, that lets you apply Mixins to the server.
Mixin support is built into the server (inspired by [PaperMixin](https://github.com/AzisabaNetwork/PaperMixin)),
using [Fabric's fork of Mixin](https://github.com/FabricMC/Mixin) and [MixinExtras](https://github.com/LlamaLad7/MixinExtras).

- Base: Minecraft / Paper **26.3**
- Threading: Chiyogami, with additional optimizations
- Mixin: built in (Fabric Mixin 0.17.5+mixin.0.8.7, MixinExtras 0.5.5; no `-javaagent` needed)
- Runtime: Java 25

Other versions: [1.21.11](https://github.com/AzisabaNetwork/ChiyoMixin/tree/ver/1.21.11)

## Distribution

The jar is a paperclip jar, just like Paper's. It does not contain the vanilla server;
on first start it downloads the vanilla server from Mojang and patches it locally
(this creates `cache/`, `versions/` and `libraries/`).

## Running

```bash
java -Xms4G -Xmx4G -jar ChiyoMixin-paperclip-26.3.local-SNAPSHOT.jar --nogui
```

### Mixin modules

- Put Mixin modules (jars) in `<server root>/modules/`. A module lists its mixin configs in the `MixinConfigs`
  attribute of its manifest. See `mixin-example/` for how to make one
- Mixin is [Fabric's fork of Mixin](https://github.com/FabricMC/Mixin) (`net.fabricmc:sponge-mixin`), which supports Java 25.
  Set `"compatibilityLevel": "JAVA_25"` in your mixin config, and compile modules against `net.fabricmc:sponge-mixin`
  instead of `org.spongepowered:mixin`. [MixinExtras](https://github.com/LlamaLad7/MixinExtras) is available as well
- Mixins can target the server and its libraries (everything in `versions/` and `libraries/`), but not plugins
- `/plugins` lists the loaded mixin configs under "Server Modules" (green: applied, red: not applied yet)
- To start without Mixin, add `-Dchiyomixin.mixin.disable=true`. For Mixin's debug log, add `-Dmixin.debug=true`
  (any other [Mixin system property](https://github.com/SpongePowered/Mixin/wiki/Mixin-Java-System-Properties) works too)

### How it works

The server jar's main class is `world.chiyomixin.mixin.launch.ChiyoMixinLauncher`. Paperclip starts it in place of
`org.bukkit.craftbukkit.Main`; it starts Mixin with its own Mixin service, then loads the server through
`MixinClassLoader`, which applies Mixin to every class as it is defined, and calls `org.bukkit.craftbukkit.Main`.
Mixin, MixinExtras and ASM are ordinary libraries of the server, so there is no java agent, no
class retransformation and no extracted working files.

### Docker / Kubernetes

CI publishes an image based on [itzg/minecraft-server](https://github.com/itzg/docker-minecraft-server)
to `ghcr.io/azisabanetwork/chiyomixin` on every push:
`26.3`, `26.3-<build>` and `latest` from `ver/26.3`; `<branch>` and `sha-<commit>` from every branch.

It runs with `TYPE=CUSTOM` and the ChiyoMixin jar baked in, so every itzg setting
(`EULA`, `MEMORY`, `JVM_OPTS`, `OPS`, ...) works as usual and the server root is `/data`.

```bash
docker run -it -p 25565:25565 -v ./server:/data -e EULA=TRUE -e MEMORY=4G ghcr.io/azisabanetwork/chiyomixin:26.3
```

On Kubernetes (or with itzg's Helm chart), use `ghcr.io/azisabanetwork/chiyomixin:<tag>` as the image
in place of `itzg/minecraft-server`. Do not set `TYPE` yourself.

The configuration file is `chiyomixin.yml`, and the API package is `world.chiyomixin`.
ChiyogamiLib (`world.chiyogami.chiyogamilib`) works as is.

## Building

Requires `git` and **JDK 25**.

```bash
./gradlew applyAllPatches
./gradlew createChiyoMixinJar
```

The distributable jar is `build/libs/ChiyoMixin-paperclip-<version>.jar`.
Local builds are versioned `26.3.local-SNAPSHOT`; with `BUILD_NUMBER` set, the version becomes `26.3.build.<number>-stable`.

## Project layout

| Path | Contents |
|---|---|
| `chiyomixin-api/` | API (sources of the ChiyoMixin-specific API) |
| `chiyomixin-server/minecraft-patches/` | Patches to the Minecraft sources |
| `chiyomixin-server/paper-patches/` | Patches to the Paper sources |
| `chiyomixin-server/src/main/java/` | ChiyoMixin's own server sources (`world.chiyomixin.mixin`: the Mixin launcher) |
| `mixin-example/` | Example Mixin module (its own Gradle build) |

## License

GPLv3 (Paper / Chiyogami).
