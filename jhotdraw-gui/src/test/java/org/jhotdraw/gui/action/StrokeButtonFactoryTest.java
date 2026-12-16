/*
 * @(#)StrokeButtonFactoryTest.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import static org.assertj.core.api.Assertions.assertThat;
import static org.jhotdraw.draw.AttributeKeys.END_DECORATION;
import static org.jhotdraw.draw.AttributeKeys.FILL_UNDER_STROKE;
import static org.jhotdraw.draw.AttributeKeys.START_DECORATION;
import static org.jhotdraw.draw.AttributeKeys.STROKE_CAP;
import static org.jhotdraw.draw.AttributeKeys.STROKE_DASHES;
import static org.jhotdraw.draw.AttributeKeys.STROKE_INNER_WIDTH_FACTOR;
import static org.jhotdraw.draw.AttributeKeys.STROKE_JOIN;
import static org.jhotdraw.draw.AttributeKeys.STROKE_PLACEMENT;
import static org.jhotdraw.draw.AttributeKeys.STROKE_TYPE;
import static org.jhotdraw.draw.AttributeKeys.STROKE_WIDTH;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.Action;
import javax.swing.JMenuItem;
import javax.swing.JToolBar;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.AttributeKeys.StrokePlacement;
import org.jhotdraw.draw.AttributeKeys.StrokeType;
import org.jhotdraw.draw.AttributeKeys.Underfill;
import org.jhotdraw.draw.DefaultDrawing;
import org.jhotdraw.draw.DefaultDrawingView;
import org.jhotdraw.draw.figure.RectangleFigure;
import org.jhotdraw.editor.DefaultDrawingEditor;
import org.jhotdraw.gui.JPopupButton;
import org.jhotdraw.utils.util.ResourceBundleUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the stroke buttons that were split out of ButtonFactory into StrokeButtonFactory. */
class StrokeButtonFactoryTest {

  static {
    System.setProperty("java.awt.headless", "true");
  }

  private final StrokeButtonFactory factory = new StrokeButtonFactory();
  private final ResourceBundleUtil labels =
      ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);
  private final List<Disposable> dsp = new ArrayList<>();
  private DefaultDrawingEditor editor;
  private RectangleFigure figure;

  @BeforeEach
  void setUp() {
    editor = new DefaultDrawingEditor();
    DefaultDrawingView view = new DefaultDrawingView();
    DefaultDrawing drawing = new DefaultDrawing();
    view.setDrawing(drawing);
    figure = new RectangleFigure(0, 0, 10, 10);
    drawing.add(figure);
    editor.add(view);
    editor.setActiveView(view);
    view.addToSelection(figure);
  }

  private static List<Component> items(JPopupButton button) {
    return Arrays.asList(button.getPopupMenu().getComponents());
  }

  private static void click(JPopupButton button, int index) {
    Action action = ((JMenuItem) items(button).get(index)).getAction();
    action.actionPerformed(new ActionEvent(button, 0, null));
  }

  @Test
  void addStrokeButtonsToRegistersEveryActionOnce() {
    JToolBar bar = new JToolBar();

    factory.addStrokeButtonsTo(bar, editor, dsp);

    // decoration, width, dashes, type, placement, cap, join
    assertThat(bar.getComponents()).hasSize(7);
    // 16 decorations + 8 widths + 7 dashes + 4 types + 9 placements + 3 caps + 3 joins
    assertThat(dsp).hasSize(50).doesNotHaveDuplicates();
  }

  @Test
  void widthButtonUsesGivenWidthsAndAppliesThem() {
    JPopupButton button =
        factory.createStrokeWidthButton(editor, new double[] {1d, 4d}, labels, dsp);

    assertThat(items(button)).hasSize(2);
    click(button, 1);
    assertThat(figure.attr().get(STROKE_WIDTH)).isEqualTo(4d);
  }

  @Test
  void dashesButtonOffersSolidLineAndDashPatterns() {
    JPopupButton button =
        factory.createStrokeDashesButton(editor, StrokeButtonFactory.DEFAULT_DASHES, labels, dsp);

    assertThat(items(button)).hasSize(StrokeButtonFactory.DEFAULT_DASHES.length);
    click(button, 1);
    assertThat(figure.attr().get(STROKE_DASHES)).containsExactly(4d, 4d);
    // the first entry is the solid line, which must be created without an exception
    click(button, 0);
    assertThat(figure.attr().get(STROKE_DASHES)).isNull();
  }

  @Test
  void typeButtonOffersBasicAndThreeDoubleStrokes() {
    JPopupButton button = factory.createStrokeTypeButton(editor, labels, dsp);

    assertThat(items(button)).hasSize(4);
    click(button, 2);
    assertThat(figure.attr().get(STROKE_TYPE)).isEqualTo(StrokeType.DOUBLE);
    assertThat(figure.attr().get(STROKE_INNER_WIDTH_FACTOR)).isEqualTo(3d);
  }

  @Test
  void placementButtonCombinesPlacementAndUnderfill() {
    JPopupButton button = factory.createStrokePlacementButton(editor, labels, dsp);

    assertThat(items(button)).hasSize(9);
    assertThat(items(button).stream()
            .map(c -> ((JMenuItem) c).getAction().getValue(Action.NAME))
            .distinct())
        .hasSize(9);
    // second row (filled), second column (inside)
    click(button, 4);
    assertThat(figure.attr().get(STROKE_PLACEMENT)).isEqualTo(StrokePlacement.INSIDE);
    assertThat(figure.attr().get(FILL_UNDER_STROKE)).isEqualTo(Underfill.FULL);
  }

  @Test
  void capAndJoinButtonsApplyTheChosenValue() {
    JPopupButton cap = factory.createStrokeCapButton(editor, labels, dsp);
    JPopupButton join = factory.createStrokeJoinButton(editor, labels, dsp);

    assertThat(items(cap)).hasSize(3);
    assertThat(items(join)).hasSize(3);
    click(cap, 1);
    click(join, 2);
    assertThat(figure.attr().get(STROKE_CAP)).isEqualTo(BasicStroke.CAP_ROUND);
    assertThat(figure.attr().get(STROKE_JOIN)).isEqualTo(BasicStroke.JOIN_MITER);
  }

  @Test
  void decorationButtonHasStartAndEndColumn() {
    JPopupButton button = factory.createStrokeDecorationButton(editor, dsp);

    assertThat(items(button)).hasSize(16);
    click(button, 0);
    click(button, 1);
    assertThat(figure.attr().get(START_DECORATION)).isNotNull();
    assertThat(figure.attr().get(END_DECORATION)).isNotNull();
    // the last row removes the decorations again
    click(button, 14);
    click(button, 15);
    assertThat(figure.attr().get(START_DECORATION)).isNull();
    assertThat(figure.attr().get(END_DECORATION)).isNull();
  }
}
