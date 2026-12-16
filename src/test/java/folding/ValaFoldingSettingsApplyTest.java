package folding;

import com.intellij.openapi.ui.TestDialog;
import com.intellij.openapi.ui.TestDialogManager;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import dev.vala.jetbrains.settings.PluginSettings;
import dev.vala.jetbrains.settings.PluginSettingsConfigurable;

/**
 * Changing only the code folding setting must not show the "Restart Required" dialog,
 * which is meant only for language server path changes.
 */
public class ValaFoldingSettingsApplyTest extends BasePlatformTestCase {

    private TestDialog previousDialog;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        // Fail the test if any Messages dialog (such as the restart prompt) is shown.
        previousDialog = TestDialogManager.setTestDialog(message -> {
            throw new AssertionError("Unexpected dialog: " + message);
        });
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            TestDialogManager.setTestDialog(previousDialog);
            PluginSettings.State state = PluginSettings.getInstance().getState();
            if (state != null) {
                state.codeFoldingEnabled = true;
            }
        } finally {
            super.tearDown();
        }
    }

    public void testFoldingOnlyChangeDoesNotPromptForRestart() throws Exception {
        PluginSettings.State state = PluginSettings.getInstance().getState();
        assertNotNull(state);
        String pathBefore = state.lspServerPath;

        PluginSettingsConfigurable configurable = new PluginSettingsConfigurable();
        configurable.createComponent();
        configurable.reset();
        try {
            // UI shows folding enabled; make the stored state differ so only folding is "modified".
            state.codeFoldingEnabled = false;
            assertTrue(configurable.isModified());

            configurable.apply();

            assertTrue(state.codeFoldingEnabled);
            assertEquals(pathBefore, state.lspServerPath);
            assertFalse(configurable.isModified());
        } finally {
            configurable.disposeUIResources();
        }
    }
}
