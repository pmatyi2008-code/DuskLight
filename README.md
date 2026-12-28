# AlkonyLight

Use a handheld torch to light nearby scenery without changing the normal view distance limits. Equip a torch, then compare the scene with an empty hand. This is a visual effect and does not change block light or spawning rules.

## Installation

This experimental Java agent targets Minecraft Java Edition **26.4.1** with Java 26. You need your own installed game. The agent checks class versions and is unsuitable for Bedrock or other Java Edition releases.

1. [Download AlkonyLight.jar](https://github.com/pmatyi2008-code/AlkonyLight/releases/download/v1.0.0/AlkonyLight.jar) and put it in a permanent folder.
2. Duplicate the 26.4.1 game profile. Keep the existing JVM arguments and append `-javaagent:/absolute/path/AlkonyLight.jar`. Replace the example with the actual path and choose a path without spaces.
3. Start the duplicated profile and test in a disposable world. Load just one Alkony agent at a time.
4. To remove the effect, delete the extra argument or switch back to your original profile. If the game updates or fails to start, use the unmodified profile.

## Build from source

Use JDK 26. Set `GAME_CP` to the classpath of your own compatible client JAR and required libraries, then run these commands from this folder in a POSIX shell.

```sh
mkdir -p build/classes
javac -cp "$GAME_CP" -d build/classes *.java
printf 'Premain-Class: TorchOnly\n\n' > build/manifest.mf
jar --create --file build/AlkonyLight.jar --manifest build/manifest.mf -C build/classes .
```

The JAR contains the agent classes. Game code and assets are supplied by your local installation. This independent utility is unaffiliated with Mojang or Microsoft.

## Feedback and support

[Report an issue](https://github.com/pmatyi2008-code/AlkonyLight/issues) with your app version, operating system and steps to reproduce it. Remove personal data and credentials from screenshots and logs.

You can support the project by sharing feedback or starring the repository. The Sponsor button will appear once GitHub Sponsors is active.

[Browse all applications](https://github.com/pmatyi2008-code/Applications)
