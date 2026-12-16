# Minecraft 26.1.2

Use Java 25 and NeoForge 26.1.2.126 or newer for Minecraft 26.1.2. The development build targets JEI 29.54.0.123 and [EMI - Port Forward 2.0.0](https://modrinth.com/mod/pf-emi/version/2.0.0%2B26.1.2%2Bneoforge). Install a recipe browser to see the viewer.

1. Put the 26.1.2 viewer JAR in `mods`. Remove any older copy of the viewer from that instance.
2. Put the ZIPs for the mods you use in `resourcepacks` and enable them in Options > Resource Packs. Leave them zipped. Disable older copies of these packs.
3. Restart the client. Try Uses on a Smithing Table, Master Ritual Stone or Golden Sacrificial Bowl. Check Recipes on the Hephaestus Forge.

The guides are client resources. Each player needs to enable their own copies. A server datapack cannot distribute these guides.

| Pack target | Guides | Changes from the 1.21.1 packs |
| --- | ---: | --- |
| Forbidden Arcanus 2.8.0 | 2 | All forge tiers share one item ID. |
| NeoVitae 1.1.54 | 36 | Ara Vitae and 35 ritual guides. Rhythm of the Beating Anvil is omitted because this version has no matching ritual layout. |
| Occultism 1.266.3 | 18 | Yellow chalk and the Minecraft lightning rod tag replace obsolete IDs. |

These versions identify the reference JARs. Machine formation and in-game guide accuracy still need verification.

## Build

From the repository root run `./gradlew -p mc26 build`. The JAR goes to `mc26/build/libs` and the resource packs to `mc26/build/resourcepacks`. Tests open the generated ZIPs and check each guide and variant.

The build shares the original Java sources through a generated source directory with API name mappings. Files in `mc26/src` take precedence. Edit the original pack sources in `release/resource-pack-sources` and the 26.1.2 conversions in `mc26/packs.gradle`. Generated files under `build` are disposable.

Use `./gradlew -p mc26 runClient` for JEI. Add `-PwithEmi` for both browsers, `-PwithEmi -PskipJeiRuntime` for EMI alone, or `-PskipJeiRuntime` for neither.
