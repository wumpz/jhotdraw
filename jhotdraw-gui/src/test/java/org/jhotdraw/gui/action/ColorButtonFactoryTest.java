/*
 * @(#)ColorButtonFactoryTest.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.jhotdraw.draw.AttributeKeys.FILL_COLOR;

import java.awt.Color;
import java.awt.Component;
import java.awt.HeadlessException;
import java.awt.IllegalComponentStateException;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.Action;
import javax.swing.JColorChooser;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.plaf.basic.BasicColorChooserUI;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.DefaultDrawing;
import org.jhotdraw.draw.DefaultDrawingView;
import org.jhotdraw.draw.action.ColorIcon;
import org.jhotdraw.draw.action.DefaultAttributeAction;
import org.jhotdraw.draw.action.DrawingColorChooserHandler;
import org.jhotdraw.draw.action.DrawingColorIcon;
import org.jhotdraw.draw.action.SelectionColorChooserHandler;
import org.jhotdraw.draw.action.SelectionColorIcon;
import org.jhotdraw.draw.event.SelectionComponentRepainter;
import org.jhotdraw.draw.figure.RectangleFigure;
import org.jhotdraw.editor.DefaultDrawingEditor;
import org.jhotdraw.gui.JPopupButton;
import org.jhotdraw.utils.util.ResourceBundleUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Tests the unified color button. Before the refactoring the three variants (EDITOR, SELECTION,
 * DRAWING) were separate copies that behaved differently; these tests run every check for every
 * kind, so a difference between the variants is now a test failure.
 */
class ColorButtonFactoryTest {

  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final List<ColorIcon> SWATCHES =
      List.of(new ColorIcon(Color.RED, "red"), new ColorIcon(Color.BLUE, "blue"));

  private final ColorButtonFactory factory = new ColorButtonFactory();
  private final ResourceBundleUtil labels =
      ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);
  private DefaultDrawingEditor editor;
  private DefaultDrawingView view;
  private RectangleFigure figure;

  @BeforeEach
  void setUp() {
    editor = new DefaultDrawingEditor();
    view = new DefaultDrawingView();
    DefaultDrawing drawing = new DefaultDrawing();
    view.setDrawing(drawing);
    figure = new RectangleFigure(0, 0, 10, 10);
    drawing.add(figure);
    editor.add(view);
    editor.setActiveView(view);
  }

  private ColorButtonSpec spec(List<ColorIcon> swatches) {
    return ColorButtonSpec.builder(editor, FILL_COLOR, "attribute.fillColor")
        .swatches(swatches, 2)
        .build();
  }

  private static List<Component> items(JPopupButton button) {
    return Arrays.asList(button.getPopupMenu().getComponents());
  }

  private static Action actionAt(JPopupButton button, int index) {
    return ((JMenuItem) items(button).get(index)).getAction();
  }

  @ParameterizedTest
  @EnumSource(ColorButtonKind.class)
  void popupContainsSwatchesNoColorAndChooser(ColorButtonKind kind) {
    JPopupButton button = factory.createColorButton(spec(SWATCHES), kind, new ArrayList<>());

    // 2 swatches + "no color" + "color chooser"
    assertThat(items(button)).hasSize(4);
    assertThat(actionAt(button, 2).getValue(Action.SHORT_DESCRIPTION))
        .isEqualTo(labels.getToolTipTextProperty("attribute.color.noColor"));
  }

  /** Difference #1: the DRAWING and EDITOR copies used the hard coded name "color". */
  @ParameterizedTest
  @EnumSource(ColorButtonKind.class)
  void chooserActionIsLocalizedForEveryKind(ColorButtonKind kind) {
    JPopupButton button = factory.createColorButton(spec(SWATCHES), kind, new ArrayList<>());

    String expected = labels.getToolTipTextProperty("attribute.color.colorChooser");
    assertThat(actionAt(button, 3).getValue(Action.NAME)).isEqualTo(expected);
    assertThat(actionAt(button, 3).getValue(Action.SHORT_DESCRIPTION)).isEqualTo(expected);
  }

  /** Difference #2: every kind registers a repainter, so every kind can be disposed. */
  @ParameterizedTest
  @EnumSource(ColorButtonKind.class)
  void registersRepainterForEveryKind(ColorButtonKind kind) {
    List<Disposable> dsp = new ArrayList<>();
    factory.createColorButton(spec(SWATCHES), kind, dsp);

    // 2 swatches + no color + chooser are disposable actions, plus the repainter
    assertThat(dsp)
        .hasAtLeastOneElementOfType(SelectionComponentRepainter.class)
        .hasSizeGreaterThanOrEqualTo(5);
  }

  /**
   * The EDITOR copy registered an anonymous repaint listener on the editor that was never removed;
   * now every kind uses the disposable SelectionComponentRepainter.
   *
   * <p>EDITOR is not listed here: its region action {@code DefaultAttributeAction} (jhotdraw-core)
   * adds an anonymous listener in its constructor that its dispose() does not remove. See
   * {@link #editorKindLeavesOnlyTheCoreListener}.
   */
  @ParameterizedTest
  @EnumSource(
      value = ColorButtonKind.class,
      names = {"SELECTION", "DRAWING"})
  void disposingRemovesAllEditorListeners(ColorButtonKind kind) {
    int before = editor.getPropertyChangeListeners().length;
    List<Disposable> dsp = new ArrayList<>();
    factory.createColorButton(spec(SWATCHES), kind, dsp);
    assertThat(editor.getPropertyChangeListeners()).hasSizeGreaterThan(before);

    dsp.forEach(Disposable::dispose);

    assertThat(editor.getPropertyChangeListeners()).hasSize(before);
  }

  /** The EDITOR copy threw a NullPointerException for null (empty) palette cells. */
  @ParameterizedTest
  @EnumSource(ColorButtonKind.class)
  void nullSwatchBecomesEmptyCell(ColorButtonKind kind) {
    List<ColorIcon> swatches = new ArrayList<>(SWATCHES);
    swatches.add(1, null);

    JPopupButton button = factory.createColorButton(spec(swatches), kind, new ArrayList<>());

    assertThat(items(button).get(1)).isInstanceOf(JPanel.class);
  }

  @ParameterizedTest
  @EnumSource(
      value = ColorButtonKind.class,
      names = {"SELECTION", "DRAWING"})
  void worksWithoutEditor(ColorButtonKind kind) {
    ColorButtonSpec spec = ColorButtonSpec.builder(null, FILL_COLOR, "attribute.fillColor")
        .swatches(SWATCHES, 2)
        .build();

    assertThat(factory.createColorButton(spec, kind, new ArrayList<>())).isNotNull();
  }

  @Test
  void selectionSwatchColorsSelectedFigure() {
    view.addToSelection(figure);
    JPopupButton button =
        factory.createColorButton(spec(SWATCHES), ColorButtonKind.SELECTION, new ArrayList<>());

    actionAt(button, 0).actionPerformed(new ActionEvent(button, 0, null));

    assertThat(figure.attr().get(FILL_COLOR)).isEqualTo(Color.RED);
  }

  @Test
  void drawingSwatchColorsDrawing() {
    JPopupButton button =
        factory.createColorButton(spec(SWATCHES), ColorButtonKind.DRAWING, new ArrayList<>());

    actionAt(button, 1).actionPerformed(new ActionEvent(button, 0, null));

    assertThat(view.getDrawing().attr().get(FILL_COLOR)).isEqualTo(Color.BLUE);
  }

  @Test
  void editorKindLeavesOnlyTheCoreListener() {
    int before = editor.getPropertyChangeListeners().length;
    List<Disposable> dsp = new ArrayList<>();
    factory.createColorButton(spec(SWATCHES), ColorButtonKind.EDITOR, dsp);

    dsp.forEach(Disposable::dispose);

    // before the refactoring the anonymous repaint listener of ButtonFactory was left behind too
    assertThat(editor.getPropertyChangeListeners()).hasSize(before + 1);
  }

  @Test
  void editorButtonHasDisposableRegionAction() {
    List<Disposable> dsp = new ArrayList<>();
    factory.createColorButton(spec(SWATCHES), ColorButtonKind.EDITOR, dsp);

    assertThat(dsp).hasAtLeastOneElementOfType(DefaultAttributeAction.class);
  }

  @Test
  void chooserButtonUsesIconOfKind() {
    JPopupButton drawing = factory.createColorChooserButton(
        spec(SWATCHES), ColorButtonKind.DRAWING, null, new ArrayList<>());
    JPopupButton selection = factory.createColorChooserButton(
        spec(SWATCHES), ColorButtonKind.SELECTION, null, new ArrayList<>());

    assertThat(drawing.getIcon()).isInstanceOf(DrawingColorIcon.class);
    assertThat(selection.getIcon()).isInstanceOf(SelectionColorIcon.class);
  }

  @Test
  void chooserButtonRejectsEditorKind() {
    ColorButtonSpec spec = spec(SWATCHES);
    List<Disposable> dsp = new ArrayList<>();
    assertThatThrownBy(
            () -> factory.createColorChooserButton(spec, ColorButtonKind.EDITOR, null, dsp))
        .isInstanceOf(IllegalArgumentException.class);
  }

  /**
   * Opens the lazy popup of a color chooser button. A headless test cannot display it, but the
   * color chooser is created and set up before the popup is made visible.
   */
  private static JColorChooser openChooser(JPopupButton button) {
    JPopupMenu popup = button.getPopupMenu();
    try {
      popup.show(null, 0, 0);
    } catch (HeadlessException | IllegalComponentStateException expected) {
      // the popup itself cannot become visible without a display
    }
    return (JColorChooser) popup.getComponent(0);
  }

  @Test
  void selectionChooserOpensWithColorOfSelectedFigure() {
    figure.attr().set(FILL_COLOR, Color.ORANGE);
    view.addToSelection(figure);
    List<Disposable> dsp = new ArrayList<>();
    JPopupButton button = factory.createColorChooserButton(
        spec(SWATCHES), ColorButtonKind.SELECTION, BasicColorChooserUI.class, dsp);

    JColorChooser chooser = openChooser(button);

    assertThat(chooser.getColor()).isEqualTo(Color.ORANGE);
    assertThat(chooser.getUI()).isInstanceOf(BasicColorChooserUI.class);
    assertThat(dsp).hasAtLeastOneElementOfType(SelectionColorChooserHandler.class);
  }

  @Test
  void drawingChooserOpensWithColorOfDrawing() {
    view.getDrawing().attr().set(FILL_COLOR, Color.CYAN);
    List<Disposable> dsp = new ArrayList<>();
    JPopupButton button =
        factory.createColorChooserButton(spec(SWATCHES), ColorButtonKind.DRAWING, null, dsp);

    JColorChooser chooser = openChooser(button);

    assertThat(chooser.getColor()).isEqualTo(Color.CYAN);
    assertThat(dsp).hasAtLeastOneElementOfType(DrawingColorChooserHandler.class);
  }

  @Test
  void chooserShowsTransparentColorWhenNoneIsSet() {
    figure.attr().set(FILL_COLOR, null);
    view.addToSelection(figure);
    // a class without createUI(JComponent) is logged and the default UI is kept
    JPopupButton button = factory.createColorChooserButton(
        spec(SWATCHES), ColorButtonKind.SELECTION, String.class, new ArrayList<>());

    JColorChooser chooser = openChooser(button);

    assertThat(chooser.getColor()).isEqualTo(new Color(0, true));
  }
}
