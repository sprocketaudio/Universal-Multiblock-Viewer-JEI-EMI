package net.sprocketgames.universalmultiblockviewer.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.stream.Stream;
import java.util.zip.ZipFile;
import net.minecraft.resources.Identifier;
import net.sprocketgames.universalmultiblockviewer.model.MaterialEntry;
import net.sprocketgames.universalmultiblockviewer.model.MultiblockMaterials;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GuidePackTest {
    @ParameterizedTest
    @CsvSource({"forbidden-arcanus,2", "neovitae,36", "occultism,18"})
    void packagedGuidesLoad(String pack, int expected) throws Exception {
        var ids = new HashSet<Identifier>();
        try (var zip = new ZipFile(System.getProperty("umv.pack." + pack))) {
            try (var reader = new InputStreamReader(zip.getInputStream(zip.getEntry("pack.mcmeta")), StandardCharsets.UTF_8)) {
                var packInfo = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("pack");
                for (String key : new String[]{"min_format", "max_format"}) {
                    assertEquals("[84,0]", packInfo.get(key).toString());
                }
            }
            for (var entry : zip.stream().filter(e -> e.getName().endsWith(".json")).toList()) {
                String path = entry.getName();
                assertTrue(path.matches("assets/[^/]+/universal_multiblock_viewer/multiblocks/.+[.]json"), path);
                try (var reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                    var json = JsonParser.parseReader(reader).getAsJsonObject();
                    var id = Identifier.parse(json.get("id").getAsString());
                    assertTrue(ids.add(id), path);
                    var guide = MultiblockDefinitionParser.parse(id, json);
                    assertFalse(json.toString().contains("occultism:chalk_glyph_gold"), path);
                    assertFalse(json.toString().contains("forbidden_arcanus:hephaestus_forge_tier_"), path);
                    for (var variant : guide.variants().values()) {
                        var materials = Stream.concat(MultiblockMaterials.forVariant(variant).stream(),
                            MultiblockMaterials.optionalForVariant(variant).stream());
                        assertEquals(variant.cells().size(), materials.mapToInt(MaterialEntry::placedCount).sum(), path);
                    }
                }
            }
        }
        assertEquals(expected, ids.size());
    }
}
