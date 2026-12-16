package dev.vala.jetbrains.folding;

import com.intellij.lang.ASTNode;
import com.intellij.lang.folding.CustomFoldingBuilder;
import com.intellij.lang.folding.FoldingDescriptor;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.psi.impl.source.tree.TreeUtil;
import com.intellij.psi.tree.IElementType;
import dev.vala.jetbrains.parser.psi.ValaTypes;
import dev.vala.jetbrains.settings.PluginSettings;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Token-based code folding for Vala.
 * <p>
 * Folds multi-line brace blocks (namespaces, types, methods, statements, initializers) and
 * multi-line block / doc comments. Custom regions ({@code // region} ... {@code // endregion})
 * are handled by {@link CustomFoldingBuilder}.
 * <p>
 * Works on lexer tokens rather than PSI structure, so folding stays available while the file
 * contains parse errors and does not depend on the language server.
 */
public class ValaFoldingBuilder extends CustomFoldingBuilder implements DumbAware {

    private static final String BRACE_PLACEHOLDER = "{...}";
    private static final String BLOCK_COMMENT_PLACEHOLDER = "/*...*/";
    private static final String DOC_COMMENT_PLACEHOLDER = "/**...*/";

    @Override
    protected void buildLanguageFoldRegions(@NotNull List<FoldingDescriptor> descriptors,
                                            @NotNull PsiElement root,
                                            @NotNull Document document,
                                            boolean quick) {
        if (!PluginSettings.isCodeFoldingEnabled()) {
            return;
        }

        Deque<ASTNode> openBraces = new ArrayDeque<>();

        for (ASTNode leaf = TreeUtil.findFirstLeaf(root.getNode()); leaf != null; leaf = TreeUtil.nextLeaf(leaf)) {
            IElementType type = leaf.getElementType();

            if (type == ValaTypes.LBRACE) {
                openBraces.push(leaf);
            } else if (type == ValaTypes.RBRACE) {
                // Tolerate unbalanced braces while the user is typing.
                if (openBraces.isEmpty()) {
                    continue;
                }
                ASTNode open = openBraces.pop();
                TextRange range = new TextRange(open.getStartOffset(), leaf.getTextRange().getEndOffset());
                addIfMultiline(descriptors, open, range, document);
            } else if (type == ValaTypes.BLOCK_COMMENT || type == ValaTypes.DOC_COMMENT) {
                addIfMultiline(descriptors, leaf, leaf.getTextRange(), document);
            }
        }
    }

    private static void addIfMultiline(@NotNull List<FoldingDescriptor> descriptors,
                                       @NotNull ASTNode node,
                                       @NotNull TextRange range,
                                       @NotNull Document document) {
        if (range.getLength() < 2 || range.getEndOffset() > document.getTextLength()) {
            return;
        }
        if (document.getLineNumber(range.getStartOffset()) == document.getLineNumber(range.getEndOffset())) {
            return;
        }
        descriptors.add(new FoldingDescriptor(node, range));
    }

    @Override
    protected String getLanguagePlaceholderText(@NotNull ASTNode node, @NotNull TextRange range) {
        IElementType type = node.getElementType();
        if (type == ValaTypes.DOC_COMMENT) {
            return DOC_COMMENT_PLACEHOLDER;
        }
        if (type == ValaTypes.BLOCK_COMMENT) {
            return BLOCK_COMMENT_PLACEHOLDER;
        }
        return BRACE_PLACEHOLDER;
    }

    /**
     * Disables {@code // region} scanning too when folding is turned off in the plugin settings.
     */
    @Override
    protected boolean isCustomFoldingRoot(@NotNull ASTNode node) {
        return PluginSettings.isCodeFoldingEnabled() && super.isCustomFoldingRoot(node);
    }

    @Override
    protected boolean isCustomFoldingCandidate(@NotNull ASTNode node) {
        return PluginSettings.isCodeFoldingEnabled() && super.isCustomFoldingCandidate(node);
    }

    @Override
    protected boolean isRegionCollapsedByDefault(@NotNull ASTNode node) {
        return false;
    }
}
