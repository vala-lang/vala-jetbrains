package folding;

import com.intellij.openapi.editor.FoldRegion;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import dev.vala.jetbrains.folding.ValaFoldingRefresher;
import dev.vala.jetbrains.settings.PluginSettings;

/**
 * Checks that toggling the setting updates fold regions in an already-open editor
 * without reopening the file or restarting the IDE.
 */
public class ValaFoldingRefresherTest extends BasePlatformTestCase {

    // language=Vala
    private static final String CODE = """
        namespace ValaTest {
            public class Hello {
                public void say_hello () {
                    print ("hi");
                }
            }
        }
        """;

    @Override
    protected void tearDown() throws Exception {
        try {
            PluginSettings.State state = PluginSettings.getInstance().getState();
            if (state != null) {
                state.codeFoldingEnabled = true;
            }
        } finally {
            super.tearDown();
        }
    }

    private FoldRegion[] regions() {
        return myFixture.getEditor().getFoldingModel().getAllFoldRegions();
    }

    public void testToggleSettingUpdatesOpenEditor() {
        myFixture.configureByText("Test.vala", CODE);
        ValaFoldingRefresher.refresh(getProject(), myFixture.getEditor());
        assertEquals(3, regions().length);

        PluginSettings.State state = PluginSettings.getInstance().getState();
        assertNotNull(state);

        state.codeFoldingEnabled = false;
        ValaFoldingRefresher.refreshOpenEditors();
        assertEquals(0, regions().length);

        state.codeFoldingEnabled = true;
        ValaFoldingRefresher.refreshOpenEditors();
        assertEquals(3, regions().length);
    }
}
