package net.sprocketgames.universalmultiblockviewer.data;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.sprocketgames.universalmultiblockviewer.dev.DevInstantBuildPlan;
import net.sprocketgames.universalmultiblockviewer.model.MultiblockDefinition;
import net.sprocketgames.universalmultiblockviewer.model.MultiblockMaterials;
import net.sprocketgames.universalmultiblockviewer.model.ResolvedAlternatives;
import net.sprocketgames.universalmultiblockviewer.viewer.PreviewTint;
import net.sprocketgames.universalmultiblockviewer.viewer.ViewerState;
import org.junit.jupiter.api.Test;

class ConfiguredPreviewTest {
    private static final String FIRST = """
        {"block":"test:controller","components":{"test:machine":"test:dryer"}}
        """;
    private static final String SECOND = FIRST.replace("dryer", "press");

    private static MultiblockDefinition parse(String palette, String cells, String uses) {
        var json = JsonParser.parseString("""
            {"format":1,"title":"Example","lookups":{"U":[%s],"R":["test:controller"]},
             "variants":[{"id":"one","palette":{%s},"layers":[["%s"]]}]}
            """.formatted(uses, palette, cells));
        return MultiblockDefinitionParser.parse(ResourceLocation.parse("test:example"), json.getAsJsonObject());
    }

    private static MultiblockDefinition one(String option) {
        return parse("\"A\":" + option, "A", "\"test:controller\"");
    }

    @Test
    void controllersWithDifferentComponentsStayDistinctAcrossLookupsAndMaterials() {
        var guide = parse("\"A\":" + FIRST + ",\"B\":" + SECOND, "ABA",
            (FIRST + "," + SECOND).replace("\"block\"", "\"item\""));
        assertEquals(2, guide.useLookups().size());
        assertNotEquals(guide.useLookups().getFirst(), guide.useLookups().getLast());
        assertTrue(guide.recipeLookups().getFirst().data().isEmpty());
        var materials = MultiblockMaterials.forVariant(guide.initialVariant());
        assertEquals(2, materials.size());
        var dryer = materials.stream().filter(m -> m.requirement().defaultBlock().presentedItem()
            .equals(guide.useLookups().getFirst())).findFirst().orElseThrow();
        assertEquals(2, dryer.count());
        assertTrue(dryer.requirement().defaultBlock().itemModel());
        assertFalse(DevInstantBuildPlan.canBuild(new ViewerState(guide)));
        assertThrows(IllegalArgumentException.class, () -> DevInstantBuildPlan.from(new ViewerState(guide)));
    }

    @Test
    void alternativesSurviveTagExpansionWithoutDoubleCounting() {
        var guide = one("{\"any_of\":[" + FIRST + "," + SECOND + "]}");
        var resolved = ResolvedAlternatives.resolve(guide.initialVariant().cells().values().iterator().next(), id -> Stream.empty());
        assertEquals(2, resolved.options().size());
        assertEquals(1, MultiblockMaterials.forVariant(guide.initialVariant()).getFirst().count());
    }

    @Test
    void customDataSupportsPackedAndLiteralTints() {
        var guide = one("""
            {"block":"test:casing","nbt":{"casingColor":-65536},"preview":{"tint_from":"casingColor"}}
            """);
        var option = guide.initialVariant().cells().values().iterator().next().defaultBlock();
        assertEquals(0xFF0000, option.tint());
        assertFalse(option.itemModel());
        var direct = one("""
            {"block":"test:casing","components":{"minecraft:custom_data":{"casingColor":-65536}},"preview":{"tint":"#FF0000"}}
            """).initialVariant().cells().values().iterator().next().defaultBlock();
        assertEquals(option, direct);
    }

    @Test
    void rejectsAmbiguousOrUnsafePreviewData() {
        for (String invalid : new String[]{
            "{\"tag\":\"test:all\",\"preview\":{\"model\":\"item\"}}",
            "{\"block\":\"test:a\",\"components\":{\"unknown\":1}}",
            "{\"block\":\"test:a\",\"nbt\":{},\"components\":{\"minecraft:custom_data\":{}}}",
            "{\"block\":\"test:a\",\"preview\":{\"model\":\"item\",\"tint\":1}}",
            "{\"block\":\"test:a\",\"preview\":{\"tint_from\":\"unknown\"}}",
            "{\"block\":\"test:a\",\"nbt\":{\"x\":" + "[".repeat(14) + "1" + "]".repeat(14) + "}}"
        }) {
            var error = assertThrows(IllegalArgumentException.class, () -> one(invalid));
            assertTrue(error.getMessage().contains("palette.A"), error.getMessage());
        }
    }

    private static net.sprocketgames.universalmultiblockviewer.model.BlockOption controller(
            String option, String uses, String recipes) {
        var json = JsonParser.parseString("""
            {"format":1,"title":"C","lookups":{"U":[%s],"R":[%s]},"variants":[
              {"id":"v","palette":{"C":%s},"layers":[["C"]]}]}
            """.formatted(uses, recipes, option));
        var guide = MultiblockDefinitionParser.parse(ResourceLocation.parse("test:example"), json.getAsJsonObject());
        return guide.initialVariant().cells().values().iterator().next().defaultBlock();
    }

    @Test
    void inheritsOneConfiguredStackAcrossBothDirections() {
        String plain = """
            {"block":"test:controller"}
            """;
        var dryer = FIRST.replace("block", "item");
        var expected = controller(FIRST, dryer, "");
        assertEquals(expected, controller(plain, dryer, ""));
        assertEquals(expected, controller(plain, "", dryer));
        assertEquals(expected, controller(plain, dryer, dryer));
        assertTrue(expected.itemModel());
        assertTrue(expected.previewOnly());
        assertFalse(expected.automaticTint());
        var other = controller(plain, dryer.replace("controller", "other"), "");
        assertTrue(other.data().isEmpty());
        assertTrue(other.automaticTint());
    }

    @Test
    void conflictingLookupsDoNotChooseAMachineAndExplicitValuesWin() {
        var dryer = FIRST.replace("block", "item");
        var press = SECOND.replace("block", "item");
        String plain = """
            {"block":"test:controller"}
            """;
        assertTrue(controller(plain, dryer, press).data().isEmpty());
        assertTrue(controller(plain, dryer + "," + press, dryer).data().isEmpty());
        assertEquals(controller(SECOND, "", press), controller(SECOND, dryer, dryer));
        var block = controller("""
            {"block":"test:controller","preview":{"model":"block"}}
            """, dryer, dryer);
        assertFalse(block.itemModel());
        assertFalse(block.automaticTint());
        assertEquals(controller(FIRST, dryer, "").data(), block.data());
        var tint = controller("""
            {"block":"test:controller","preview":{"tint":"#102030"}}
            """, dryer, "");
        assertFalse(tint.itemModel());
        assertEquals(0x102030, tint.tint());
        var casing = controller("""
            {"block":"test:casing","preview":{"model":"block"}}
            """, dryer, "");
        assertFalse(casing.automaticTint());
    }

    @Test
    void fallsBackOnlyForMissingOrBlackColours() {
        assertTrue(PreviewTint.missing(0));
        assertTrue(PreviewTint.missing(0xFF000000));
        assertTrue(PreviewTint.missing(-1));
        assertFalse(PreviewTint.missing(0xFF123456));
        assertEquals(-1, PreviewTint.itemFallback(-1));
        assertEquals(-1, PreviewTint.itemFallback(0));
        assertEquals(0xDE641B, PreviewTint.itemFallback(0xFFDE641B));
    }

    @Test
    void rejectsDuplicateConfiguredLookupsAndUnrecognisedFields() {
        String target = FIRST.replace("\"block\"", "\"item\"");
        assertThrows(IllegalArgumentException.class, () -> parse("\"A\":" + FIRST, "A", target + "," + target));
        var error = assertThrows(IllegalArgumentException.class, () ->
            parse("", "", "{\"item\":\"test:a\",\"component\":{}}"));
        assertTrue(error.getMessage().contains("lookups.U[0].component"));
    }
}
