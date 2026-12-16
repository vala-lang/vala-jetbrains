package folding;

import com.intellij.lang.folding.FoldingDescriptor;
import com.intellij.lang.folding.LanguageFolding;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import dev.vala.jetbrains.folding.ValaFoldingBuilder;
import dev.vala.jetbrains.settings.PluginSettings;

import java.util.Arrays;
import java.util.List;

public class ValaFoldingBuilderTest extends BasePlatformTestCase {

    private List<String> foldedTexts(String code) {
        myFixture.configureByText("Test.vala", code);
        FoldingDescriptor[] descriptors = LanguageFolding.buildFoldingDescriptors(
            new ValaFoldingBuilder(), myFixture.getFile(), myFixture.getEditor().getDocument(), false);
        String text = myFixture.getEditor().getDocument().getText();
        return Arrays.stream(descriptors)
            .map(d -> d.getRange().substring(text))
            .toList();
    }

    public void testFoldsMultilineBraceBlocks() {
        // language=Vala
        String code = """
            namespace ValaTest {
                public class Hello {
                    public void say_hello () {
                        if (true) { print ("one line"); }
                    }
                }
            }
            """;

        List<String> folds = foldedTexts(code);

        // namespace, class, method — but not the single-line if block
        assertEquals(3, folds.size());
        assertTrue(folds.stream().allMatch(f -> f.startsWith("{") && f.endsWith("}")));
        assertFalse(folds.contains("{ print (\"one line\"); }"));
    }

    public void testFoldsMultilineComments() {
        // language=Vala
        String code = """
            /**
             * Doc comment
             */
            void main () {
                /* block
                   comment */
                /* single line */
            }
            """;

        List<String> folds = foldedTexts(code);

        assertTrue(folds.contains("/**\n * Doc comment\n */"));
        assertTrue(folds.contains("/* block\n       comment */"));
        assertFalse(folds.contains("/* single line */"));
    }

    public void testIgnoresBracesInStringsAndToleratesUnbalancedBraces() {
        // language=Vala
        String code = """
            void main () {
                var s = "{ not a block";
            }
            }
            """;

        List<String> folds = foldedTexts(code);

        assertEquals(1, folds.size());
        assertTrue(folds.get(0).startsWith("{\n"));
    }

    public void testNoFoldsWhenDisabledInSettings() {
        // language=Vala
        String code = """
            // region Helpers
            /*
             * comment
             */
            void main () {
                print ("hi");
            }
            // endregion
            """;

        PluginSettings.State state = PluginSettings.getInstance().getState();
        assertNotNull(state);
        state.codeFoldingEnabled = false;
        try {
            assertEmpty(foldedTexts(code));
        } finally {
            state.codeFoldingEnabled = true;
        }
        assertEquals(3, foldedTexts(code).size());
    }

    public void testFoldsCustomRegions() {
        // language=Vala
        String code = """
            // region Helpers
            int one () { return 1; }
            int two () { return 2; }
            // endregion
            """;

        List<String> folds = foldedTexts(code);

        assertEquals(1, folds.size());
        assertTrue(folds.get(0).startsWith("// region Helpers"));
    }
}
