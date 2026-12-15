/*
 * @(#)ToolButtonFactory.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javax.swing.Action;
import javax.swing.ButtonGroup;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import org.jhotdraw.action.edit.CopyAction;
import org.jhotdraw.action.edit.CutAction;
import org.jhotdraw.action.edit.DuplicateAction;
import org.jhotdraw.action.edit.PasteAction;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.DrawingEditor;
import org.jhotdraw.draw.action.BringToFrontAction;
import org.jhotdraw.draw.action.GroupAction;
import org.jhotdraw.draw.action.SelectSameAction;
import org.jhotdraw.draw.action.SendToBackAction;
import org.jhotdraw.draw.action.UngroupAction;
import org.jhotdraw.draw.event.ToolAdapter;
import org.jhotdraw.draw.event.ToolEvent;
import org.jhotdraw.draw.event.ToolListener;
import org.jhotdraw.draw.tool.DelegationSelectionTool;
import org.jhotdraw.draw.tool.Tool;
import org.jhotdraw.utils.util.ResourceBundleUtil;

/** Creates tool bar buttons for drawing tools and the actions of the selection tool. */
public class ToolButtonFactory {

  private static final String TOOL_BUTTON_GROUP = "toolButtonGroup";
  private static final String TOOL_HANDLER = "toolHandler";

  private static class ToolButtonListener implements ItemListener {

    private final Tool tool;
    private final DrawingEditor editor;

    ToolButtonListener(Tool t, DrawingEditor editor) {
      this.tool = t;
      this.editor = editor;
    }

    @Override
    public void itemStateChanged(ItemEvent evt) {
      if (evt.getStateChange() == ItemEvent.SELECTED) {
        editor.setTool(tool);
      }
    }
  }

  public Collection<Action> createDrawingActions(DrawingEditor editor, List<Disposable> dsp) {
    List<Action> list = new ArrayList<>();
    list.add(new CutAction());
    list.add(new CopyAction());
    list.add(new PasteAction());
    SelectSameAction selectSame = new SelectSameAction(editor);
    list.add(selectSame);
    dsp.add(selectSame);
    return list;
  }

  public Collection<Action> createSelectionActions(DrawingEditor editor) {
    List<Action> a = new ArrayList<>();
    a.add(new DuplicateAction());
    a.add(null); // separator
    a.add(new GroupAction(editor));
    a.add(new UngroupAction(editor));
    a.add(null); // separator
    a.add(new BringToFrontAction(editor));
    a.add(new SendToBackAction(editor));
    return a;
  }

  public JToggleButton addSelectionToolTo(
      JToolBar tb,
      DrawingEditor editor,
      Collection<Action> drawingActions,
      Collection<Action> selectionActions) {
    Tool selectionTool = new DelegationSelectionTool(drawingActions, selectionActions);
    return addSelectionToolTo(tb, editor, selectionTool);
  }

  public JToggleButton addSelectionToolTo(JToolBar tb, DrawingEditor editor, Tool selectionTool) {
    ResourceBundleUtil labels = ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);
    ButtonGroup group;
    if (tb.getClientProperty(TOOL_BUTTON_GROUP) instanceof ButtonGroup existing) {
      group = existing;
    } else {
      group = new ButtonGroup();
      tb.putClientProperty(TOOL_BUTTON_GROUP, group);
    }
    // Selection tool
    editor.setTool(selectionTool);
    final JToggleButton defaultToolButton = new JToggleButton();
    if (!(tb.getClientProperty(TOOL_HANDLER) instanceof ToolListener)) {
      ToolListener toolHandler = new ToolAdapter() {
        @Override
        public void toolDone(ToolEvent event) {
          defaultToolButton.setSelected(true);
        }
      };
      tb.putClientProperty(TOOL_HANDLER, toolHandler);
    }
    labels.configureToolBarButton(defaultToolButton, "selectionTool");
    defaultToolButton.setSelected(true);
    defaultToolButton.addItemListener(new ToolButtonListener(selectionTool, editor));
    defaultToolButton.setFocusable(false);
    group.add(defaultToolButton);
    tb.add(defaultToolButton);
    return defaultToolButton;
  }

  /** Method addSelectionToolTo must have been invoked prior to this on the JToolBar. */
  public JToggleButton addToolTo(
      JToolBar tb, DrawingEditor editor, Tool tool, String labelKey, ResourceBundleUtil labels) {
    ButtonGroup group = (ButtonGroup) tb.getClientProperty(TOOL_BUTTON_GROUP);
    ToolListener toolHandler = (ToolListener) tb.getClientProperty(TOOL_HANDLER);
    JToggleButton t = new JToggleButton();
    labels.configureToolBarButton(t, labelKey);
    t.addItemListener(new ToolButtonListener(tool, editor));
    t.setFocusable(false);
    tool.addToolListener(toolHandler);
    group.add(t);
    tb.add(t);
    return t;
  }
}
