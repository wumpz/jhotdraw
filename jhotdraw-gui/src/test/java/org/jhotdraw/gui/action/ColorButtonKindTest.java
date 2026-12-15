/*
 * @(#)ColorButtonKindTest.java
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
import javax.swing.JColorChooser;
import javax.swing.JPopupMenu;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.DefaultDrawing;
import org.jhotdraw.draw.DefaultDrawingView;
import org.jhotdraw.draw.action.DrawingColorChooserHandler;
import org.jhotdraw.draw.action.SelectionColorChooserHandler;
import org.jhotdraw.draw.figure.RectangleFigure;
import org.jhotdraw.editor.DefaultDrawingEditor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the parts of the color button that differ between EDITOR, SELECTION and DRAWING. */
class ColorButtonKindTest {

  static {
    System.setProperty("java.awt.headless", "true");
  }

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
    editor.setDefaultAttribute(FILL_COLOR, Color.GREEN);
    figure.attr().set(FILL_COLOR, Color.RED);
    drawing.attr().set(FILL_COLOR, Color.BLUE);
  }

  @Test
  void editorShowsTheDefaultColor() {
    view.addToSelection(figure);

    assertThat(ColorButtonKind.EDITOR.currentColor(editor, FILL_COLOR)).isEqualTo(Color.GREEN);
  }

  @Test
  void selectionShowsColorOfSelectedFigureOrDefault() {
    assertThat(ColorButtonKind.SELECTION.currentColor(editor, FILL_COLOR)).isEqualTo(Color.GREEN);

    view.addToSelection(figure);

    assertThat(ColorButtonKind.SELECTION.currentColor(editor, FILL_COLOR)).isEqualTo(Color.RED);
  }

  @Test
  void drawingShowsColorOfDrawingOrDefault() {
    assertThat(ColorButtonKind.DRAWING.currentColor(editor, FILL_COLOR)).isEqualTo(Color.BLUE);

    editor.setActiveView(null);

    assertThat(ColorButtonKind.DRAWING.currentColor(editor, FILL_COLOR)).isEqualTo(Color.GREEN);
  }

  @Test
  void chooserHandlerMatchesTheKind() {
    JColorChooser chooser = new JColorChooser();
    JPopupMenu popup = new JPopupMenu();

    Disposable selection =
        ColorButtonKind.SELECTION.chooserHandler(editor, FILL_COLOR, chooser, popup);
    Disposable drawing = ColorButtonKind.DRAWING.chooserHandler(editor, FILL_COLOR, chooser, popup);

    assertThat(selection).isInstanceOf(SelectionColorChooserHandler.class);
    assertThat(drawing).isInstanceOf(DrawingColorChooserHandler.class);
  }

  @Test
  void editorHasNoChooserHandler() {
    JColorChooser chooser = new JColorChooser();
    JPopupMenu popup = new JPopupMenu();

    assertThatThrownBy(
            () -> ColorButtonKind.EDITOR.chooserHandler(editor, FILL_COLOR, chooser, popup))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void onlyEditorHasARegionAction() {
    ColorButtonSpec spec =
        ColorButtonSpec.builder(editor, FILL_COLOR, "attribute.fillColor").build();

    assertThat(ColorButtonKind.EDITOR.regionAction(spec)).isNotNull();
    assertThat(ColorButtonKind.SELECTION.regionAction(spec)).isNull();
    assertThat(ColorButtonKind.DRAWING.regionAction(spec)).isNull();
  }
}
