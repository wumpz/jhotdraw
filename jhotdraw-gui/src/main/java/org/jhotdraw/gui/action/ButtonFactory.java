/*
 * @(#)ButtonFactory.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import static org.jhotdraw.draw.AttributeKeys.FILL_COLOR;
import static org.jhotdraw.draw.AttributeKeys.FONT_BOLD;
import static org.jhotdraw.draw.AttributeKeys.FONT_FACE;
import static org.jhotdraw.draw.AttributeKeys.FONT_ITALIC;
import static org.jhotdraw.draw.AttributeKeys.FONT_UNDERLINE;
import static org.jhotdraw.draw.AttributeKeys.STROKE_COLOR;
import static org.jhotdraw.draw.AttributeKeys.TEXT_COLOR;

import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.Action;
import javax.swing.JButton;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.text.StyledEditorKit;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.AttributeKey;
import org.jhotdraw.draw.DrawingEditor;
import org.jhotdraw.draw.DrawingView;
import org.jhotdraw.draw.action.AbstractSelectedAction;
import org.jhotdraw.draw.action.AlignAction;
import org.jhotdraw.draw.action.ApplyAttributesAction;
import org.jhotdraw.draw.action.AttributeToggler;
import org.jhotdraw.draw.action.BringToFrontAction;
import org.jhotdraw.draw.action.ColorIcon;
import org.jhotdraw.draw.action.MoveAction;
import org.jhotdraw.draw.action.PickAttributesAction;
import org.jhotdraw.draw.action.SendToBackAction;
import org.jhotdraw.draw.tool.Tool;
import org.jhotdraw.gui.JComponentPopup;
import org.jhotdraw.gui.JFontChooser;
import org.jhotdraw.gui.JPopupButton;
import org.jhotdraw.utils.util.ActionUtil;
import org.jhotdraw.utils.util.ResourceBundleUtil;

/**
 * ButtonFactory.
 *
 * <p>Static facade kept for backwards compatibility. The buttons are created by specialised
 * factories, split by responsibility: {@link ColorButtonFactory}, {@link ToolButtonFactory}, {@link
 * StrokeButtonFactory} and {@link ZoomButtonFactory}. New code should use these factories directly
 * (they use instance methods and can therefore be replaced in tests).
 *
 * <p>Design pattern:<br>
 * Name: Abstract Factory.<br>
 * Role: Abstract Factory.<br>
 * Partners: org.jhotdraw.samples.draw.DrawApplicationModel as Client,
 * org.jhotdraw.samples.draw.DrawView as Client, org.jhotdraw.samples.draw.DrawingPanel as Client.
 *
 * <p>FIXME - All buttons created using the ButtonFactory must automatically become
 * disabled/enabled, when the DrawingEditor is disabled/enabled.
 */
public class ButtonFactory {

  /** Mac OS X 'Apple Color Palette'. This palette has 8 columns. */
  public static final List<ColorIcon> DEFAULT_COLORS =
      Collections.unmodifiableList(ColorButtonFactory.DEFAULT_COLORS);

  public static final int DEFAULT_COLORS_COLUMN_COUNT =
      ColorButtonFactory.DEFAULT_COLORS_COLUMN_COUNT;

  /** Websave color palette as used by Macromedia Fireworks. This palette has 19 columns. */
  public static final List<ColorIcon> WEBSAVE_COLORS =
      Collections.unmodifiableList(ColorButtonFactory.WEBSAVE_COLORS);

  public static final int WEBSAVE_COLORS_COLUMN_COUNT =
      ColorButtonFactory.WEBSAVE_COLORS_COLUMN_COUNT;

  /** HSB color palette with 12 columns, see {@link ColorButtonFactory#HSB_COLORS}. */
  public static final List<ColorIcon> HSB_COLORS =
      Collections.unmodifiableList(ColorButtonFactory.HSB_COLORS);

  public static final int HSB_COLORS_COLUMN_COUNT = ColorButtonFactory.HSB_COLORS_COLUMN_COUNT;

  /** Same palette as HSB_COLORS, but all color values are specified in the sRGB color space. */
  public static final List<ColorIcon> HSB_COLORS_AS_RGB =
      Collections.unmodifiableList(ColorButtonFactory.HSB_COLORS_AS_RGB);

  public static final int HSB_COLORS_AS_RGB_COLUMN_COUNT =
      ColorButtonFactory.HSB_COLORS_AS_RGB_COLUMN_COUNT;

  private static final ColorButtonFactory COLOR_BUTTONS = new ColorButtonFactory();
  private static final ToolButtonFactory TOOL_BUTTONS = new ToolButtonFactory();
  private static final StrokeButtonFactory STROKE_BUTTONS = new StrokeButtonFactory();
  private static final ZoomButtonFactory ZOOM_BUTTONS = new ZoomButtonFactory();

  /** Prevent instance creation. */
  private ButtonFactory() {}

  private static ResourceBundleUtil defaultLabels() {
    return ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);
  }

  // ---------------------------------------------------------------------------------------------
  // Tools -> ToolButtonFactory
  // ---------------------------------------------------------------------------------------------

  public static Collection<Action> createDrawingActions(DrawingEditor editor) {
    return createDrawingActions(editor, new ArrayList<>());
  }

  public static Collection<Action> createDrawingActions(
      DrawingEditor editor, List<Disposable> dsp) {
    return TOOL_BUTTONS.createDrawingActions(editor, dsp);
  }

  public static Collection<Action> createSelectionActions(DrawingEditor editor) {
    return TOOL_BUTTONS.createSelectionActions(editor);
  }

  public static JToggleButton addSelectionToolTo(JToolBar tb, DrawingEditor editor) {
    return addSelectionToolTo(
        tb, editor, createDrawingActions(editor), createSelectionActions(editor));
  }

  public static JToggleButton addSelectionToolTo(
      JToolBar tb,
      DrawingEditor editor,
      Collection<Action> drawingActions,
      Collection<Action> selectionActions) {
    return TOOL_BUTTONS.addSelectionToolTo(tb, editor, drawingActions, selectionActions);
  }

  public static JToggleButton addSelectionToolTo(
      JToolBar tb, DrawingEditor editor, Tool selectionTool) {
    return TOOL_BUTTONS.addSelectionToolTo(tb, editor, selectionTool);
  }

  /** Method addSelectionToolTo must have been invoked prior to this on the JToolBar. */
  public static JToggleButton addToolTo(
      JToolBar tb, DrawingEditor editor, Tool tool, String labelKey, ResourceBundleUtil labels) {
    return TOOL_BUTTONS.addToolTo(tb, editor, tool, labelKey, labels);
  }

  // ---------------------------------------------------------------------------------------------
  // Zoom -> ZoomButtonFactory
  // ---------------------------------------------------------------------------------------------

  public static void addZoomButtonsTo(JToolBar bar, DrawingEditor editor) {
    bar.add(createZoomButton(editor));
  }

  public static AbstractButton createZoomButton(DrawingEditor editor) {
    return ZOOM_BUTTONS.createZoomButton(editor);
  }

  public static AbstractButton createZoomButton(DrawingView view) {
    return ZOOM_BUTTONS.createZoomButton(view);
  }

  public static AbstractButton createZoomButton(DrawingView view, double[] factors) {
    return ZOOM_BUTTONS.createZoomButton(view, factors);
  }

  // ---------------------------------------------------------------------------------------------
  // Colors -> ColorButtonFactory
  // ---------------------------------------------------------------------------------------------

  /** Creates toolbar buttons and adds them to the specified JToolBar */
  public static void addAttributesButtonsTo(JToolBar bar, DrawingEditor editor) {
    bar.add(new PickAttributesAction(editor)).setFocusable(false);
    bar.add(new ApplyAttributesAction(editor)).setFocusable(false);
    bar.addSeparator();
    addColorButtonsTo(bar, editor);
    bar.addSeparator();
    addStrokeButtonsTo(bar, editor);
    bar.addSeparator();
    addFontButtonsTo(bar, editor);
  }

  public static void addColorButtonsTo(JToolBar bar, DrawingEditor editor) {
    addColorButtonsTo(bar, editor, DEFAULT_COLORS, DEFAULT_COLORS_COLUMN_COUNT);
  }

  public static void addColorButtonsTo(
      JToolBar bar, DrawingEditor editor, List<ColorIcon> colors, int columnCount) {
    COLOR_BUTTONS.addColorButtonsTo(bar, editor, colors, columnCount);
  }

  public static JPopupButton createColorButtonText(DrawingEditor editor) {
    return createColorButtonText(editor, DEFAULT_COLORS, DEFAULT_COLORS_COLUMN_COUNT);
  }

  public static JPopupButton createColorButtonText(
      DrawingEditor editor, List<ColorIcon> colors, int columnCount) {
    return createEditorColorButton(editor, TEXT_COLOR, "attribute.textColor", colors, columnCount);
  }

  public static JPopupButton createColorButtonFill(DrawingEditor editor) {
    return createColorButtonFill(editor, DEFAULT_COLORS, DEFAULT_COLORS_COLUMN_COUNT);
  }

  public static JPopupButton createColorButtonFill(
      DrawingEditor editor, List<ColorIcon> colors, int columnCount) {
    return createEditorColorButton(editor, FILL_COLOR, "attribute.fillColor", colors, columnCount);
  }

  public static JPopupButton createColorButtonStroke(DrawingEditor editor) {
    return createColorButtonStroke(editor, DEFAULT_COLORS, DEFAULT_COLORS_COLUMN_COUNT);
  }

  public static JPopupButton createColorButtonStroke(
      DrawingEditor editor, List<ColorIcon> colors, int columnCount) {
    return createEditorColorButton(
        editor, STROKE_COLOR, "attribute.strokeColor", colors, columnCount);
  }

  private static JPopupButton createEditorColorButton(
      DrawingEditor editor,
      AttributeKey<Color> key,
      String labelKey,
      List<ColorIcon> colors,
      int columnCount) {
    return COLOR_BUTTONS.createEditorColorButton(editor, key, labelKey, colors, columnCount);
  }

  // ---------------------------------------------------------------------------------------------
  // Strokes -> StrokeButtonFactory
  // ---------------------------------------------------------------------------------------------

  public static void addStrokeButtonsTo(JToolBar bar, DrawingEditor editor) {
    STROKE_BUTTONS.addStrokeButtonsTo(bar, editor, new ArrayList<>());
  }

  public static JPopupButton createStrokeWidthButton(DrawingEditor editor) {
    return createStrokeWidthButton(
        editor, new double[] {0d, 0.5d, 1d, 2d, 3d, 5d, 9d, 13d}, defaultLabels());
  }

  public static JPopupButton createStrokeWidthButton(
      DrawingEditor editor, ResourceBundleUtil labels) {
    return createStrokeWidthButton(editor, StrokeButtonFactory.DEFAULT_WIDTHS, labels);
  }

  public static JPopupButton createStrokeWidthButton(DrawingEditor editor, double[] widths) {
    return createStrokeWidthButton(editor, widths, defaultLabels());
  }

  public static JPopupButton createStrokeWidthButton(
      DrawingEditor editor, double[] widths, ResourceBundleUtil labels) {
    return STROKE_BUTTONS.createStrokeWidthButton(editor, widths, labels, new ArrayList<>());
  }

  public static JPopupButton createStrokeDecorationButton(DrawingEditor editor) {
    return STROKE_BUTTONS.createStrokeDecorationButton(editor, new ArrayList<>());
  }

  public static JPopupButton createStrokeDashesButton(DrawingEditor editor) {
    return createStrokeDashesButton(editor, defaultLabels());
  }

  public static JPopupButton createStrokeDashesButton(
      DrawingEditor editor, ResourceBundleUtil labels) {
    return createStrokeDashesButton(editor, StrokeButtonFactory.DEFAULT_DASHES, labels);
  }

  public static JPopupButton createStrokeDashesButton(DrawingEditor editor, double[][] dashes) {
    return createStrokeDashesButton(editor, dashes, defaultLabels());
  }

  public static JPopupButton createStrokeDashesButton(
      DrawingEditor editor, double[][] dashes, ResourceBundleUtil labels) {
    return createStrokeDashesButton(editor, dashes, labels, new ArrayList<>());
  }

  public static JPopupButton createStrokeDashesButton(
      DrawingEditor editor, double[][] dashes, ResourceBundleUtil labels, List<Disposable> dsp) {
    return STROKE_BUTTONS.createStrokeDashesButton(editor, dashes, labels, dsp);
  }

  public static JPopupButton createStrokeTypeButton(DrawingEditor editor) {
    return STROKE_BUTTONS.createStrokeTypeButton(editor, defaultLabels(), new ArrayList<>());
  }

  public static JPopupButton createStrokePlacementButton(DrawingEditor editor) {
    return STROKE_BUTTONS.createStrokePlacementButton(editor, defaultLabels(), new ArrayList<>());
  }

  public static JPopupButton createStrokeCapButton(DrawingEditor editor) {
    return createStrokeCapButton(editor, defaultLabels());
  }

  public static JPopupButton createStrokeCapButton(
      DrawingEditor editor, ResourceBundleUtil labels) {
    return createStrokeCapButton(editor, labels, new ArrayList<>());
  }

  public static JPopupButton createStrokeCapButton(
      DrawingEditor editor, ResourceBundleUtil labels, List<Disposable> dsp) {
    return STROKE_BUTTONS.createStrokeCapButton(editor, labels, dsp);
  }

  public static JPopupButton createStrokeJoinButton(DrawingEditor editor) {
    return createStrokeJoinButton(editor, defaultLabels());
  }

  public static JPopupButton createStrokeJoinButton(
      DrawingEditor editor, ResourceBundleUtil labels) {
    return createStrokeJoinButton(editor, labels, new ArrayList<>());
  }

  public static JPopupButton createStrokeJoinButton(
      DrawingEditor editor, ResourceBundleUtil labels, List<Disposable> dsp) {
    return STROKE_BUTTONS.createStrokeJoinButton(editor, labels, dsp);
  }

  // ---------------------------------------------------------------------------------------------
  // Fonts
  // ---------------------------------------------------------------------------------------------

  public static void addFontButtonsTo(JToolBar bar, DrawingEditor editor) {
    bar.add(createFontButton(editor));
    bar.add(createFontStyleBoldButton(editor));
    bar.add(createFontStyleItalicButton(editor));
    bar.add(createFontStyleUnderlineButton(editor));
  }

  public static JPopupButton createFontButton(DrawingEditor editor) {
    return createFontButton(editor, defaultLabels());
  }

  public static JPopupButton createFontButton(DrawingEditor editor, ResourceBundleUtil labels) {
    return createFontButton(editor, FONT_FACE, labels);
  }

  public static JPopupButton createFontButton(
      DrawingEditor editor, AttributeKey<Font> key, ResourceBundleUtil labels) {
    return createFontButton(editor, key, labels, new ArrayList<>());
  }

  public static JPopupButton createFontButton(
      DrawingEditor editor,
      AttributeKey<Font> key,
      ResourceBundleUtil labels,
      List<Disposable> dsp) {
    JPopupButton fontPopupButton = new JPopupButton();
    labels.configureToolBarButton(fontPopupButton, "attribute.font");
    fontPopupButton.setFocusable(false);
    JComponentPopup popupMenu = new JComponentPopup();
    JFontChooser fontChooser = new JFontChooser();
    dsp.add(new FontChooserHandler(editor, key, fontChooser, popupMenu));
    popupMenu.add(fontChooser);
    fontPopupButton.setPopupMenu(popupMenu);
    fontPopupButton.setFocusable(false);
    return fontPopupButton;
  }

  public static JButton createFontStyleBoldButton(DrawingEditor editor) {
    return createFontStyleBoldButton(editor, defaultLabels());
  }

  public static JButton createFontStyleBoldButton(DrawingEditor editor, ResourceBundleUtil labels) {
    return createFontStyleBoldButton(editor, labels, new ArrayList<>());
  }

  // dsp is kept for API compatibility: AttributeToggler registers no listeners to dispose.
  @SuppressWarnings("java:S1172")
  public static JButton createFontStyleBoldButton(
      DrawingEditor editor, ResourceBundleUtil labels, List<Disposable> dsp) {
    return createFontStyleButton(
        labels,
        "attribute.fontStyle.bold",
        new AttributeToggler<>(
            editor, FONT_BOLD, Boolean.TRUE, Boolean.FALSE, new StyledEditorKit.BoldAction()));
  }

  public static JButton createFontStyleItalicButton(DrawingEditor editor) {
    return createFontStyleItalicButton(editor, defaultLabels());
  }

  public static JButton createFontStyleItalicButton(
      DrawingEditor editor, ResourceBundleUtil labels) {
    return createFontStyleItalicButton(editor, labels, new ArrayList<>());
  }

  // dsp is kept for API compatibility: AttributeToggler registers no listeners to dispose.
  @SuppressWarnings("java:S1172")
  public static JButton createFontStyleItalicButton(
      DrawingEditor editor, ResourceBundleUtil labels, List<Disposable> dsp) {
    return createFontStyleButton(
        labels,
        "attribute.fontStyle.italic",
        new AttributeToggler<>(
            editor, FONT_ITALIC, Boolean.TRUE, Boolean.FALSE, new StyledEditorKit.ItalicAction()));
  }

  public static JButton createFontStyleUnderlineButton(DrawingEditor editor) {
    return createFontStyleUnderlineButton(editor, defaultLabels());
  }

  public static JButton createFontStyleUnderlineButton(
      DrawingEditor editor, ResourceBundleUtil labels) {
    return createFontStyleUnderlineButton(editor, labels, new ArrayList<>());
  }

  // dsp is kept for API compatibility: AttributeToggler registers no listeners to dispose.
  @SuppressWarnings("java:S1172")
  public static JButton createFontStyleUnderlineButton(
      DrawingEditor editor, ResourceBundleUtil labels, List<Disposable> dsp) {
    return createFontStyleButton(
        labels,
        "attribute.fontStyle.underline",
        new AttributeToggler<>(
            editor,
            FONT_UNDERLINE,
            Boolean.TRUE,
            Boolean.FALSE,
            new StyledEditorKit.UnderlineAction()));
  }

  private static JButton createFontStyleButton(
      ResourceBundleUtil labels, String labelKey, AbstractAction toggler) {
    JButton btn = new JButton();
    labels.configureToolBarButton(btn, labelKey);
    btn.setFocusable(false);
    toggler.putValue(ActionUtil.UNDO_PRESENTATION_NAME_KEY, labels.getString(labelKey + ".text"));
    btn.addActionListener(toggler);
    return btn;
  }

  // ---------------------------------------------------------------------------------------------
  // Alignment, grid, attributes
  // ---------------------------------------------------------------------------------------------

  /** Creates toolbar buttons and adds them to the specified JToolBar */
  public static void addAlignmentButtonsTo(JToolBar bar, DrawingEditor editor) {
    addAlignmentButtonsTo(bar, editor, new ArrayList<>());
  }

  /** Creates toolbar buttons and adds them to the specified JToolBar. */
  public static void addAlignmentButtonsTo(
      JToolBar bar, DrawingEditor editor, List<Disposable> dsp) {
    addToolBarAction(bar, new AlignAction.West(editor), dsp);
    addToolBarAction(bar, new AlignAction.East(editor), dsp);
    addToolBarAction(bar, new AlignAction.Horizontal(editor), dsp);
    addToolBarAction(bar, new AlignAction.North(editor), dsp);
    addToolBarAction(bar, new AlignAction.South(editor), dsp);
    addToolBarAction(bar, new AlignAction.Vertical(editor), dsp);
    bar.addSeparator();
    addToolBarAction(bar, new MoveAction.West(editor), dsp);
    addToolBarAction(bar, new MoveAction.East(editor), dsp);
    addToolBarAction(bar, new MoveAction.North(editor), dsp);
    addToolBarAction(bar, new MoveAction.South(editor), dsp);
    bar.addSeparator();
    addToolBarAction(bar, new BringToFrontAction(editor), dsp);
    addToolBarAction(bar, new SendToBackAction(editor), dsp);
  }

  private static void addToolBarAction(
      JToolBar bar, AbstractSelectedAction action, List<Disposable> dsp) {
    bar.add(action).setFocusable(false);
    dsp.add(action);
  }

  /** Creates a button which toggles between two GridConstrainer for a DrawingView. */
  public static AbstractButton createToggleGridButton(final DrawingView view) {
    final JToggleButton toggleButton = new JToggleButton();
    defaultLabels().configureToolBarButton(toggleButton, "view.toggleGrid");
    toggleButton.setFocusable(false);
    toggleButton.addItemListener(event -> view.setConstrainerVisible(toggleButton.isSelected()));
    view.addPropertyChangeListener(evt -> {
      if (DrawingView.CONSTRAINER_VISIBLE_PROPERTY.equals(evt.getPropertyName())) {
        toggleButton.setSelected(view.isConstrainerVisible());
      }
    });
    return toggleButton;
  }

  public static JButton createPickAttributesButton(DrawingEditor editor) {
    return createPickAttributesButton(editor, new ArrayList<>());
  }

  public static JButton createPickAttributesButton(DrawingEditor editor, List<Disposable> dsp) {
    return createAttributesButton(new PickAttributesAction(editor), dsp);
  }

  /**
   * Creates a button that applies the default attributes of the editor to the current selection.
   */
  public static JButton createApplyAttributesButton(DrawingEditor editor) {
    return createApplyAttributesButton(editor, new ArrayList<>());
  }

  public static JButton createApplyAttributesButton(DrawingEditor editor, List<Disposable> dsp) {
    return createAttributesButton(new ApplyAttributesAction(editor), dsp);
  }

  private static JButton createAttributesButton(
      AbstractSelectedAction action, List<Disposable> dsp) {
    JButton btn = new JButton(action);
    dsp.add(action);
    if (btn.getIcon() != null) {
      btn.putClientProperty("hideActionText", Boolean.TRUE);
    }
    btn.setHorizontalTextPosition(JButton.CENTER);
    btn.setVerticalTextPosition(JButton.BOTTOM);
    btn.setText(null);
    btn.setFocusable(false);
    return btn;
  }
}
