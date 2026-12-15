/*
 * @(#)ToolButtonFactoryTest.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javax.swing.Action;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.action.SelectSameAction;
import org.jhotdraw.draw.tool.DelegationSelectionTool;
import org.jhotdraw.editor.DefaultDrawingEditor;
import org.jhotdraw.utils.util.ResourceBundleUtil;
import org.junit.jupiter.api.Test;

/** Tests the tool bar buttons that were split out of ButtonFactory into ToolButtonFactory. */
class ToolButtonFactoryTest {

  static {
    System.setProperty("java.awt.headless", "true");
  }

  /** A tool that can signal "done", like a creation tool after a figure was drawn. */
  private static final class FinishingTool extends DelegationSelectionTool {
    private static final long serialVersionUID = 1L;

    void finish() {
      fireToolDone();
    }
  }

  private final ToolButtonFactory factory = new ToolButtonFactory();
  private final DefaultDrawingEditor editor = new DefaultDrawingEditor();
  private final ResourceBundleUtil labels =
      ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);

  @Test
  void drawingActionsRegisterOnlyTheDisposableAction() {
    List<Disposable> dsp = new ArrayList<>();

    Collection<Action> actions = factory.createDrawingActions(editor, dsp);

    // cut, copy, paste, select same
    assertThat(actions).hasSize(4);
    assertThat(dsp).singleElement().isInstanceOf(SelectSameAction.class);
  }

  @Test
  void selectionActionsContainTwoSeparators() {
    Collection<Action> actions = factory.createSelectionActions(editor);

    assertThat(actions).hasSize(7).containsNull();
    assertThat(actions.stream().filter(a -> a == null)).hasSize(2);
  }

  @Test
  void selectionToolBecomesActiveAndSelected() {
    JToolBar bar = new JToolBar();
    FinishingTool selectionTool = new FinishingTool();

    JToggleButton button = factory.addSelectionToolTo(bar, editor, selectionTool);

    assertThat(editor.getTool()).isSameAs(selectionTool);
    assertThat(button.isSelected()).isTrue();
    assertThat(bar.getComponents()).containsExactly(button);
  }

  @Test
  void selectionToolWithActionsIsADelegationSelectionTool() {
    JToolBar bar = new JToolBar();

    factory.addSelectionToolTo(
        bar,
        editor,
        factory.createDrawingActions(editor, new ArrayList<>()),
        factory.createSelectionActions(editor));

    assertThat(editor.getTool()).isInstanceOf(DelegationSelectionTool.class);
  }

  @Test
  void toolButtonActivatesToolAndReturnsToSelectionWhenDone() {
    JToolBar bar = new JToolBar();
    JToggleButton selectionButton = factory.addSelectionToolTo(bar, editor, new FinishingTool());
    FinishingTool tool = new FinishingTool();
    JToggleButton toolButton = factory.addToolTo(bar, editor, tool, "selectionTool", labels);

    toolButton.setSelected(true);

    assertThat(editor.getTool()).isSameAs(tool);
    assertThat(selectionButton.isSelected()).isFalse();

    tool.finish();

    assertThat(selectionButton.isSelected()).isTrue();
    assertThat(toolButton.isSelected()).isFalse();
  }

  @Test
  void secondSelectionToolSharesTheButtonGroup() {
    JToolBar bar = new JToolBar();
    JToggleButton first = factory.addSelectionToolTo(bar, editor, new FinishingTool());
    JToggleButton second = factory.addSelectionToolTo(bar, editor, new FinishingTool());

    first.setSelected(true);

    assertThat(second.isSelected()).isFalse();
  }
}
