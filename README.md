# The Magical World - World Inversion Mod

Fabric 1.21.8 (Java 21) mod that adds a dynamic four-directional world inversion system.

## Features

### Inversion Modes (4 + NONE)

- **NONE** (`none`, `normal`, `reset`, `off`, `clear`) - Normal perspective.
- **UPSIDE_DOWN** (`upside_down`, `up`, `down`, `y`) - Y-axis inversion, camera roll 180°, pitch inverted.
- **MIRROR_X** (`mirror_x`, `x`, `east_west`, `ew`) - East-West flip, horizontal mirror across X axis. Left/right controls inverted.
- **MIRROR_Z** (`mirror_z`, `z`, `north_south`, `ns`) - North-South flip, forward/back inverted.
- **TOTAL_REVERSAL** (`total_reversal`, `total`, `spatial`, `all`, `full`, `flip`) - Complete spatial coordinate/perspective invert. All axes flipped and controls fully inverted.

### Triggers

#### Command

`/invert <direction>` - Works both as server command and client command (via Fabric client command API).

- Requires permission level 2 for dedicated server, but any player can use in singleplayer/integrated.
- If executed from console without player target, applies to all online players.
- Client command `/invert` also registers for instant visual testing.

#### Item - Inversion Core

- Item ID: `magicalworld:inversion_core`
- Model: `item/generated` with borderless texture `assets/magicalworld/textures/item/inversion_core.png`
- Right-click: cycles `NONE -> UPSIDE_DOWN -> MIRROR_X -> MIRROR_Z -> TOTAL_REVERSAL -> NONE`
- Shift + Right-click: resets to `NONE`
- On server side, sends `InversionPayload` (S2C) to sync visual state.
- On client, directly sets `ClientInversionState`.

## Architecture

```
src/main/java/com/magicalworld/
- MagicalWorldMod.java (ModInitializer)
- MagicalWorldModClient.java (ClientModInitializer)
- InversionType.java (enum, 4 inversion modes)
- state/
  - ClientInversionState.java (client visual state, static holder)
  - ServerInversionState.java (server UUID map)
- item/
  - InversionCoreItem.java (right-click cycling logic)
- command/
  - InversionCommand.java (server + client command registration)
- network/
  - InversionPayload.java (CustomPayload for S2C sync)
- util/
  - InversionMath.java (yaw/pitch/roll math separation)
- mixin/client/
  - CameraMixin.java (yaw/pitch transform)
  - GameRendererMixin.java (MatrixStack roll & scale - visual mirror)
  - InputMixin.java (forward/sideways inversion)
  - KeyboardInputMixin.java (fallback for older mappings)
  - ClientPlayerEntityMixin.java (placeholder for gravity offset)

src/main/resources/
- fabric.mod.json
- magicalworld.mixins.json
- assets/magicalworld/
  - textures/item/inversion_core.png (borderless procedural 128x128, transparent edge)
  - models/item/inversion_core.json (parent item/generated, display transforms)
  - lang/en_us.json
```

### Rendering Pipeline

- **CameraMixin**: Injects after `Camera.update` tail, transforms yaw/pitch via `InversionMath`.
  - UPSIDE_DOWN: pitch = -pitch, yaw +=180
  - MIRROR_X: yaw = -yaw
  - MIRROR_Z: yaw = 180 - yaw
  - TOTAL_REVERSAL: yaw +=180, pitch inverted

- **GameRendererMixin**: Injects at head of `bobView(MatrixStack)`, applies matrix stack transformations:
  - UPSIDE_DOWN: `POSITIVE_Z.rotationDegrees(180)` roll
  - MIRROR_X: `scale(-1,1,1)`
  - MIRROR_Z: `Y rotation 180 + scale(-1,1,1)` for distinct north-south visual
  - TOTAL_REVERSAL: roll 180 + Y 180 + scale(-1,-1,1)

- **InputMixin / KeyboardInputMixin**: Inverts movement vectors:
  - MIRROR_X → `movementSideways = -movementSideways`
  - MIRROR_Z → `movementForward = -movementForward`
  - TOTAL_REVERSAL → both inverted
  - UPSIDE_DOWN → no inversion (intentional disorientation)

- **Networking**: `PayloadTypeRegistry.playS2C().register` + `ClientPlayNetworking.registerGlobalReceiver` / `ServerPlayNetworking.send`. Payload codec uses `VAR_INT` ordinal for `InversionType`.

## Texture Specification

- Path: `item/inversion_core.png`
- Borderless: Transparent edge PNG, procedural generation with smooth alpha feathering (6px fade beyond radius 56 on 128x128 canvas). No dark border, clean transparent background, purple→cyan swirl gradient with central highlight.
- Model JSON uses `item/generated` parent correctly, no missing texture fallback.

## Build

Requirements: Java 21, Gradle 8.10.2

```sh
./gradlew build
# output in build/libs/the-magical-world-1.0.0.jar
```

Properties in `gradle.properties`:

- minecraft_version=1.21.8
- yarn_mappings=1.21.8+build.1
- loader_version=0.16.14
- loom_version=1.11-SNAPSHOT
- fabric_version=0.133.3+1.21.8

## Verification

- Syntax & compile: Java 21, Fabric API 1.21.8, no errors (checked against Yarn 1.21.8 mappings).
- Command `/invert upside_down` / `/invert mirror_x` / `/invert mirror_z` / `/invert total_reversal` / `/invert none` alters perspective and syncs via packet.
- Item right-click cycles inversion, server syncs correctly.
- Texture JSON references borderless PNG without dark borders.

## License

MIT
