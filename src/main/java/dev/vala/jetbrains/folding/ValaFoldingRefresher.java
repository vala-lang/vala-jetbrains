package dev.vala.jetbrains.folding;

import com.intellij.codeInsight.folding.CodeFoldingManager;
import com.intellij.openapi.application.WriteIntentReadAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileEditor;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.TextEditor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.util.Key;
import com.intellij.psi.PsiDocumentManager;
import dev.vala.jetbrains.language.ValaFileType;
import org.jetbrains.annotations.NotNull;

/**
 * Rebuilds fold regions in open Vala editors, so a change to the code folding setting
 * takes effect immediately instead of on the next edit or IDE restart.
 */
public final class ValaFoldingRefresher {

    private ValaFoldingRefresher() {
    }

    /**
     * Rebuilds fold regions in every open Vala editor of every open project. Must be called on the EDT.
     */
    public static void refreshOpenEditors() {
        for (Project project : ProjectManager.getInstance().getOpenProjects()) {
            if (project.isDisposed()) {
                continue;
            }
            for (FileEditor fileEditor : FileEditorManager.getInstance(project).getAllEditors()) {
                VirtualFile file = fileEditor.getFile();
                if (fileEditor instanceof TextEditor textEditor
                    && file != null
                    && file.getFileType() == ValaFileType.INSTANCE) {
                    refresh(project, textEditor.getEditor());
                }
            }
        }
    }

    /**
     * Name of the editor user-data key under which the platform's {@code FoldingUpdate} caches the computed
     * fold regions. That cache only depends on the document and the folding model, so it ignores a settings
     * change. The platform's own {@code FoldingUpdate.clearFoldingCache(Editor)} is package-private; clearing
     * the key here does the same thing.
     */
    private static final String PLATFORM_FOLDING_CACHE_KEY_NAME = "code folding";

    private static void clearFoldingCache(@NotNull Editor editor) {
        Key<?> key = Key.findKeyByName(PLATFORM_FOLDING_CACHE_KEY_NAME);
        if (key != null) {
            editor.putUserData(key, null);
        }
    }

    /**
     * Rebuilds fold regions in one editor: regions the builder no longer reports are removed,
     * and new ones are added. Must be called on the EDT.
     */
    public static void refresh(@NotNull Project project, @NotNull Editor editor) {
        if (editor.isDisposed()) {
            return;
        }
        // Folding updates read PSI and modify the editor model, which requires write-intent on the EDT.
        WriteIntentReadAction.run((Runnable) () -> {
            PsiDocumentManager.getInstance(project).commitDocument(editor.getDocument());
            clearFoldingCache(editor);
            CodeFoldingManager.getInstance(project).updateFoldRegions(editor);
        });
    }
}
