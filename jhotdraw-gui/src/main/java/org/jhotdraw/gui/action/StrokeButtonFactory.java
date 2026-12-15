/*
 * @(#)StrokeButtonFactory.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JToolBar;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.AttributeKey;
import org.jhotdraw.draw.AttributeKeys.StrokePlacement;
import org.jhotdraw.draw.AttributeKeys.StrokeType;
import org.jhotdraw.draw.AttributeKeys.Underfill;
import org.jhotdraw.draw.DrawingEditor;
import org.jhotdraw.draw.action.AttributeAction;
import org.jhotdraw.draw.action.LineDecorationIcon;
import org.jhotdraw.draw.action.StrokeIcon;
import org.jhotdraw.draw.decoration.ArrowTip;
import org.jhotdraw.draw.decoration.LineDecoration;
import org.jhotdraw.gui.JPopupButton;
import org.jhotdraw.utils.geom.DoubleStroke;
import org.jhotdraw.utils.util.ActionUtil;
import org.jhotdraw.utils.util.ResourceBundleUtil;

/** Creates buttons that change the stroke attributes of figures. */
public class StrokeButtonFactory {

  static final double[] DEFAULT_WIDTHS = {0.5d, 1d, 2d, 3d, 5d, 9d, 13d};
  static final double[][] DEFAULT_DASHES = {
    null, {4d, 4d}, {2d, 2d}, {4d, 2d}, {2d, 4d}, {8d, 2d}, {6d, 2d, 2d, 2d}
  };

  public void addStrokeButtonsTo(JToolBar bar, DrawingEditor editor, List<Disposable> dsp) {
    ResourceBundleUtil labels = ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);
    bar.add(createStrokeDecorationButton(editor, dsp));
    bar.add(createStrokeWidthButton(
        editor, new double[] {0d, 0.5d, 1d, 2d, 3d, 5d, 9d, 13d}, labels, dsp));
    bar.add(createStrokeDashesButton(editor, DEFAULT_DASHES, labels, dsp));
    bar.add(createStrokeTypeButton(editor, labels, dsp));
    bar.add(createStrokePlacementButton(editor, labels, dsp));
    bar.add(createStrokeCapButton(editor, labels, dsp));
    bar.add(createStrokeJoinButton(editor, labels, dsp));
  }

  public JPopupButton createStrokeWidthButton(
      DrawingEditor editor, double[] widths, ResourceBundleUtil labels, List<Disposable> dsp) {
    JPopupButton popupButton = createPopupButton(labels, "attribute.strokeWidth");
    for (double width : widths) {
      Icon icon = new StrokeIcon(
          new BasicStroke((float) width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL));
      AttributeAction a =
          new AttributeAction(editor, STROKE_WIDTH, width, Double.toString(width), icon);
      a.putValue(
          ActionUtil.UNDO_PRESENTATION_NAME_KEY, labels.getString("attribute.strokeWidth.text"));
      addItem(popupButton, a, icon, dsp);
    }
    return popupButton;
  }

  public JPopupButton createStrokeDecorationButton(DrawingEditor editor, List<Disposable> dsp) {
    ResourceBundleUtil labels = ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);
    JPopupButton popupButton = createPopupButton(labels, "attribute.strokeDecoration");
    popupButton.setColumnCount(2, false);
    LineDecoration[] decorations = {
      // Arrow
      new ArrowTip(0.35, 12, 11.3),
      // Arrow
      new ArrowTip(0.35, 13, 7),
      // Generalization triangle
      new ArrowTip(Math.PI / 5, 12, 9.8, true, true, false),
      // Dependency arrow
      new ArrowTip(Math.PI / 6, 12, 0, false, true, false),
      // Link arrow
      new ArrowTip(Math.PI / 11, 13, 0, false, true, true),
      // Aggregation diamond
      new ArrowTip(Math.PI / 6, 10, 18, false, true, false),
      // Composition diamond
      new ArrowTip(Math.PI / 6, 10, 18, true, true, true),
      null
    };
    for (LineDecoration decoration : decorations) {
      addItem(
          popupButton,
          new AttributeAction(
              editor, START_DECORATION, decoration, null, new LineDecorationIcon(decoration, true)),
          null,
          dsp);
      addItem(
          popupButton,
          new AttributeAction(
              editor, END_DECORATION, decoration, null, new LineDecorationIcon(decoration, false)),
          null,
          dsp);
    }
    return popupButton;
  }

  public JPopupButton createStrokeDashesButton(
      DrawingEditor editor, double[][] dashes, ResourceBundleUtil labels, List<Disposable> dsp) {
    JPopupButton popupButton = createPopupButton(labels, "attribute.strokeDashes");
    for (double[] dash : dashes) {
      // a null dash array means a solid line; BasicStroke rejects an empty one
      float[] dashArray = dash == null ? null : toFloats(dash);
      Icon icon = new StrokeIcon(
          new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 10f, dashArray, 0));
      addItem(popupButton, new AttributeAction(editor, STROKE_DASHES, dash, null, icon), icon, dsp);
    }
    return popupButton;
  }

  public JPopupButton createStrokeTypeButton(
      DrawingEditor editor, ResourceBundleUtil labels, List<Disposable> dsp) {
    JPopupButton popupButton = createPopupButton(labels, "attribute.strokeType");
    addItem(
        popupButton,
        new AttributeAction(
            editor,
            STROKE_TYPE,
            StrokeType.BASIC,
            labels.getString("attribute.strokeType.basic"),
            new StrokeIcon(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL))),
        null,
        dsp);
    for (double factor : new double[] {2d, 3d, 4d}) {
      Map<AttributeKey<?>, Object> attr = new HashMap<>();
      attr.put(STROKE_TYPE, StrokeType.DOUBLE);
      attr.put(STROKE_INNER_WIDTH_FACTOR, factor);
      addItem(
          popupButton,
          new AttributeAction(
              editor,
              attr,
              labels.getString("attribute.strokeType.double"),
              new StrokeIcon(new DoubleStroke(factor, 1))),
          null,
          dsp);
    }
    return popupButton;
  }

  public JPopupButton createStrokePlacementButton(
      DrawingEditor editor, ResourceBundleUtil labels, List<Disposable> dsp) {
    JPopupButton popupButton = createPopupButton(labels, "attribute.strokePlacement");
    Underfill[] underfills = {Underfill.CENTER, Underfill.FULL, Underfill.NONE};
    String[] suffixes = {"", "Filled", "Unfilled"};
    StrokePlacement[] placements = {
      StrokePlacement.CENTER, StrokePlacement.INSIDE, StrokePlacement.OUTSIDE
    };
    for (int i = 0; i < underfills.length; i++) {
      for (StrokePlacement placement : placements) {
        Map<AttributeKey<?>, Object> attr = new HashMap<>();
        attr.put(STROKE_PLACEMENT, placement);
        attr.put(FILL_UNDER_STROKE, underfills[i]);
        String labelKey = "attribute.strokePlacement." + placementName(placement) + suffixes[i];
        addAttributeItem(popupButton, editor, attr, labels.getString(labelKey), dsp);
      }
    }
    return popupButton;
  }

  public JPopupButton createStrokeCapButton(
      DrawingEditor editor, ResourceBundleUtil labels, List<Disposable> dsp) {
    JPopupButton popupButton = createPopupButton(labels, "attribute.strokeCap");
    addAttributeItem(
        popupButton,
        editor,
        STROKE_CAP,
        BasicStroke.CAP_BUTT,
        labels,
        "attribute.strokeCap.butt",
        dsp);
    addAttributeItem(
        popupButton,
        editor,
        STROKE_CAP,
        BasicStroke.CAP_ROUND,
        labels,
        "attribute.strokeCap.round",
        dsp);
    addAttributeItem(
        popupButton,
        editor,
        STROKE_CAP,
        BasicStroke.CAP_SQUARE,
        labels,
        "attribute.strokeCap.square",
        dsp);
    return popupButton;
  }

  public JPopupButton createStrokeJoinButton(
      DrawingEditor editor, ResourceBundleUtil labels, List<Disposable> dsp) {
    JPopupButton popupButton = createPopupButton(labels, "attribute.strokeJoin");
    addAttributeItem(
        popupButton,
        editor,
        STROKE_JOIN,
        BasicStroke.JOIN_BEVEL,
        labels,
        "attribute.strokeJoin.bevel",
        dsp);
    addAttributeItem(
        popupButton,
        editor,
        STROKE_JOIN,
        BasicStroke.JOIN_ROUND,
        labels,
        "attribute.strokeJoin.round",
        dsp);
    addAttributeItem(
        popupButton,
        editor,
        STROKE_JOIN,
        BasicStroke.JOIN_MITER,
        labels,
        "attribute.strokeJoin.miter",
        dsp);
    return popupButton;
  }

  private static JPopupButton createPopupButton(ResourceBundleUtil labels, String labelKey) {
    JPopupButton popupButton = new JPopupButton();
    labels.configureToolBarButton(popupButton, labelKey);
    popupButton.setFocusable(false);
    return popupButton;
  }

  private static <T> void addAttributeItem(
      JPopupButton popupButton,
      DrawingEditor editor,
      AttributeKey<T> key,
      T value,
      ResourceBundleUtil labels,
      String labelKey,
      List<Disposable> dsp) {
    Map<AttributeKey<?>, Object> attr = new HashMap<>();
    attr.put(key, value);
    addAttributeItem(popupButton, editor, attr, labels.getString(labelKey), dsp);
  }

  private static void addAttributeItem(
      JPopupButton popupButton,
      DrawingEditor editor,
      Map<AttributeKey<?>, Object> attr,
      String name,
      List<Disposable> dsp) {
    addItem(popupButton, new AttributeAction(editor, attr, name, null), null, dsp);
  }

  private static void addItem(
      JPopupButton popupButton, AttributeAction action, Icon disabledIcon, List<Disposable> dsp) {
    AbstractButton btn = popupButton.add(action);
    if (disabledIcon != null) {
      btn.setDisabledIcon(disabledIcon);
    }
    dsp.add(action);
  }

  private static float[] toFloats(double[] values) {
    float[] result = new float[values.length];
    for (int i = 0; i < values.length; i++) {
      result[i] = (float) values[i];
    }
    return result;
  }

  private static String placementName(StrokePlacement placement) {
    return switch (placement) {
      case CENTER -> "center";
      case INSIDE -> "inside";
      case OUTSIDE -> "outside";
    };
  }
}
