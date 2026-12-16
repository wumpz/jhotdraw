/*
 * @(#)ButtonFactoryTest.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.jhotdraw.draw.AttributeKeys.FONT_FACE;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.DefaultDrawing;
import org.jhotdraw.draw.DefaultDrawingView;
import org.jhotdraw.draw.action.ApplyAttributesAction;
import org.jhotdraw.draw.action.BringToFrontAction;
import org.jhotdraw.draw.action.ColorIcon;
import org.jhotdraw.draw.action.EditorColorIcon;
import org.jhotdraw.draw.action.PickAttributesAction;
import org.jhotdraw.draw.action.SendToBackAction;
import org.jhotdraw.draw.tool.DelegationSelectionTool;
import org.jhotdraw.editor.DefaultDrawingEditor;
import org.jhotdraw.gui.JPopupButton;
import org.jhotdraw.utils.util.ActionUtil;
import org.jhotdraw.utils.util.ResourceBundleUtil;
import org.junit.jupiter.api.Test;

/**
 * Regression tests for bugs that were hidden by the "assignment in argument" pattern, and tests
 * that the static facade still behaves like the former ButtonFactory.
 */
class ButtonFactoryTest {

  static {
    System.setProperty("java.awt.headless", "true");
  }

  private final DefaultDrawingEditor editor = new DefaultDrawingEditor();

  /**
   * {@code bar.add(new BringToFrontAction(editor)); dsp.add(d);} registered the previous action
   * (MoveAction.South) twice and never disposed BringToFront/SendToBack.
   */
  @Test
  void alignmentButtonsRegisterEveryActionOnce() {
    List<Disposable> dsp = new ArrayList<>();

    ButtonFactory.addAlignmentButtonsTo(new JToolBar(), editor, dsp);

    assertThat(dsp)
        .hasSize(12)
        .doesNotHaveDuplicates()
        .hasAtLeastOneElementOfType(BringToFrontAction.class)
        .hasAtLeastOneElementOfType(SendToBackAction.class);
  }

  /** {@code createStrokeWidthButton(editor, widths)} ignored the widths argument. */
  @Test
  void strokeWidthButtonUsesGivenWidths() {
    JPopupButton button = ButtonFactory.createStrokeWidthButton(editor, new double[] {1d, 2d});

    assertThat(button.getPopupMenu().getComponentCount()).isEqualTo(2);
  }

  @Test
  void strokePlacementButtonHasNineDistinctEntries() {
    JPopupButton button = ButtonFactory.createStrokePlacementButton(editor);

    assertThat(button.getPopupMenu().getComponentCount()).isEqualTo(9);
  }

  @Test
  void attributeButtonsAreCreatedForAllColorKeys() {
    JToolBar bar = new JToolBar();

    ButtonFactory.addColorButtonsTo(bar, editor);

    assertThat(bar.getComponentCount()).isEqualTo(3);
  }

  // --- the static facade must keep the behaviour of every former overload ---------------------

  private static int itemCount(JPopupButton button) {
    return button.getPopupMenu().getComponentCount();
  }

  @Test
  void strokeOverloadsUseTheirDefaults() {
    ResourceBundleUtil labels = ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);

    // the no-argument variant offers an additional "0" width
    assertThat(itemCount(ButtonFactory.createStrokeWidthButton(editor))).isEqualTo(8);
    assertThat(itemCount(ButtonFactory.createStrokeWidthButton(editor, labels))).isEqualTo(7);
    assertThat(itemCount(ButtonFactory.createStrokeDashesButton(editor))).isEqualTo(7);
    assertThat(itemCount(ButtonFactory.createStrokeDashesButton(editor, labels)))
        .isEqualTo(7);
    assertThat(itemCount(ButtonFactory.createStrokeDashesButton(editor, new double[][] {null})))
        .isEqualTo(1);
    assertThat(itemCount(ButtonFactory.createStrokeDecorationButton(editor))).isEqualTo(16);
    assertThat(itemCount(ButtonFactory.createStrokeTypeButton(editor))).isEqualTo(4);
    assertThat(itemCount(ButtonFactory.createStrokeCapButton(editor))).isEqualTo(3);
    assertThat(itemCount(ButtonFactory.createStrokeJoinButton(editor))).isEqualTo(3);
  }

  @Test
  void strokeOverloadsWithDisposablesRegisterTheirActions() {
    ResourceBundleUtil labels = ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);
    List<Disposable> dsp = new ArrayList<>();

    ButtonFactory.createStrokeCapButton(editor, labels, dsp);
    ButtonFactory.createStrokeJoinButton(editor, labels, dsp);
    ButtonFactory.createStrokeDashesButton(editor, new double[][] {null, {1d, 1d}}, labels, dsp);

    assertThat(dsp).hasSize(8).doesNotHaveDuplicates();
  }

  @Test
  void colorOverloadsCreateEditorButtonsWithThePalette() {
    List<ColorIcon> twoColors =
        List.of(new ColorIcon(Color.RED, "red"), new ColorIcon(Color.BLUE, "blue"));

    // palette + "no color" + "color chooser"
    int defaultItems = ButtonFactory.DEFAULT_COLORS.size() + 2;
    assertThat(itemCount(ButtonFactory.createColorButtonText(editor))).isEqualTo(defaultItems);
    assertThat(itemCount(ButtonFactory.createColorButtonFill(editor))).isEqualTo(defaultItems);
    assertThat(itemCount(ButtonFactory.createColorButtonStroke(editor))).isEqualTo(defaultItems);
    assertThat(itemCount(ButtonFactory.createColorButtonFill(editor, twoColors, 2)))
        .isEqualTo(4);
    assertThat(ButtonFactory.createColorButtonStroke(editor).getIcon())
        .isInstanceOf(EditorColorIcon.class);
  }

  @Test
  void paletteConstantsAreReadOnlyViewsOfTheColorFactory() {
    assertThat(ButtonFactory.DEFAULT_COLORS).isEqualTo(ColorButtonFactory.DEFAULT_COLORS);
    assertThat(ButtonFactory.WEBSAVE_COLORS).isEqualTo(ColorButtonFactory.WEBSAVE_COLORS);
    assertThat(ButtonFactory.HSB_COLORS).isEqualTo(ColorButtonFactory.HSB_COLORS);
    assertThat(ButtonFactory.HSB_COLORS_AS_RGB).isEqualTo(ColorButtonFactory.HSB_COLORS_AS_RGB);
    List<ColorIcon> colors = ButtonFactory.DEFAULT_COLORS;
    assertThatThrownBy(colors::clear).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void attributesToolBarContainsAllGroups() {
    JToolBar bar = new JToolBar();

    ButtonFactory.addAttributesButtonsTo(bar, editor);

    // pick + apply, 3 colors, 7 strokes, 4 fonts and 3 separators
    assertThat(bar.getComponentCount()).isEqualTo(2 + 3 + 7 + 4 + 3);
  }

  @Test
  void toolOverloadsAddSelectionAndToolButtons() {
    JToolBar bar = new JToolBar();
    ResourceBundleUtil labels = ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);

    JToggleButton selection = ButtonFactory.addSelectionToolTo(bar, editor);
    ButtonFactory.addToolTo(bar, editor, new DelegationSelectionTool(), "selectionTool", labels);

    assertThat(selection.isSelected()).isTrue();
    assertThat(bar.getComponentCount()).isEqualTo(2);
    assertThat(ButtonFactory.createDrawingActions(editor)).hasSize(4);
  }

  @Test
  void zoomOverloadsCreatePopupButtons() {
    DefaultDrawingView view = new DefaultDrawingView();
    view.setDrawing(new DefaultDrawing());
    JToolBar bar = new JToolBar();

    ButtonFactory.addZoomButtonsTo(bar, editor);

    assertThat(bar.getComponentCount()).isEqualTo(1);
    assertThat(itemCount((JPopupButton) ButtonFactory.createZoomButton(view))).isEqualTo(11);
    assertThat(itemCount((JPopupButton) ButtonFactory.createZoomButton(view, new double[] {1})))
        .isEqualTo(1);
  }

  @Test
  void fontButtonsRegisterTheChooserHandler() {
    List<Disposable> dsp = new ArrayList<>();
    JToolBar bar = new JToolBar();

    ButtonFactory.createFontButton(editor, FONT_FACE, defaultLabels(), dsp);
    ButtonFactory.addFontButtonsTo(bar, editor);

    assertThat(dsp).singleElement().isInstanceOf(FontChooserHandler.class);
    assertThat(bar.getComponentCount()).isEqualTo(4);
    assertThat(((JButton) bar.getComponent(1)).getActionListeners()).hasSize(1);
  }

  @Test
  void fontStyleButtonsHaveTheirLocalizedUndoName() {
    JButton bold = ButtonFactory.createFontStyleBoldButton(editor, defaultLabels());
    JButton italic = ButtonFactory.createFontStyleItalicButton(editor, defaultLabels());
    JButton underline = ButtonFactory.createFontStyleUnderlineButton(editor, defaultLabels());

    for (JButton button : List.of(bold, italic, underline)) {
      AbstractAction toggler = (AbstractAction) button.getActionListeners()[0];
      assertThat(toggler.getValue(ActionUtil.UNDO_PRESENTATION_NAME_KEY)).isNotNull();
    }
  }

  @Test
  void toggleGridButtonFollowsTheView() {
    DefaultDrawingView view = new DefaultDrawingView();
    AbstractButton button = ButtonFactory.createToggleGridButton(view);

    button.setSelected(true);
    assertThat(view.isConstrainerVisible()).isTrue();

    view.setConstrainerVisible(false);
    assertThat(button.isSelected()).isFalse();
  }

  @Test
  void attributesButtonsRegisterTheirActions() {
    List<Disposable> dsp = new ArrayList<>();

    JButton pick = ButtonFactory.createPickAttributesButton(editor, dsp);
    JButton apply = ButtonFactory.createApplyAttributesButton(editor, dsp);

    assertThat(dsp).hasSize(2);
    assertThat(pick.getText()).isNull();
    assertThat(apply.getAction()).isInstanceOf(ApplyAttributesAction.class);
    assertThat(ButtonFactory.createPickAttributesButton(editor).getAction())
        .isInstanceOf(PickAttributesAction.class);
  }

  private static ResourceBundleUtil defaultLabels() {
    return ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);
  }
}
