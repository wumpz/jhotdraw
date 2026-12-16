/*
 * @(#)ColorButtonSpec.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jhotdraw.draw.AttributeKey;
import org.jhotdraw.draw.DrawingEditor;
import org.jhotdraw.draw.action.ColorIcon;
import org.jhotdraw.utils.util.ResourceBundleUtil;

/**
 * Parameter object describing a color button (Introduce Parameter Object).
 *
 * <p>Replaces the up to 9 positional parameters of the former {@code
 * ButtonFactory.create*ColorButton(...)} overloads. Optional values get sensible defaults, so that
 * callers only specify what differs:
 *
 * <pre>{@code
 * ColorButtonSpec spec = ColorButtonSpec.builder(editor, FILL_COLOR, "attribute.fillColor")
 *     .swatches(ColorButtonFactory.WEBSAVE_COLORS, ColorButtonFactory.WEBSAVE_COLORS_COLUMN_COUNT)
 *     .defaultAttribute(FILL_GRADIENT, null)
 *     .build();
 * }</pre>
 *
 * @param editor The DrawingEditor (may be {@code null}).
 * @param attributeKey The AttributeKey of the color.
 * @param swatches The color palette of the popup menu; {@code null} elements are rendered as empty
 *     cells.
 * @param columnCount The number of columns of the color palette.
 * @param labelKey The resource bundle key used for retrieving the icon and the tooltip.
 * @param labels The resource bundle.
 * @param defaultAttributes Attributes which are also applied when a color is selected, for example
 *     to clear a gradient that would otherwise hide the color.
 * @param colorShape This shape is superimposed on the icon of the button and drawn with the current
 *     color.
 */
public record ColorButtonSpec(
    DrawingEditor editor,
    AttributeKey<Color> attributeKey,
    List<ColorIcon> swatches,
    int columnCount,
    String labelKey,
    ResourceBundleUtil labels,
    Map<AttributeKey<?>, Object> defaultAttributes,
    Shape colorShape) {

  /** Resource bundle used when no other bundle is specified. */
  public static final String DEFAULT_LABELS = "org.jhotdraw.draw.Labels";

  public ColorButtonSpec {
    Objects.requireNonNull(attributeKey, "attributeKey");
    Objects.requireNonNull(labelKey, "labelKey");
    Objects.requireNonNull(labels, "labels");
    // List.copyOf/Map.copyOf reject null elements, but null swatches and null attribute values
    // are legal here.
    swatches =
        swatches == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(swatches));
    defaultAttributes = defaultAttributes == null
        ? Map.of()
        : Collections.unmodifiableMap(new HashMap<>(defaultAttributes));
    if (colorShape == null) {
      colorShape = defaultColorShape();
    }
  }

  /** The default color shape: a bar at the bottom of a 22 x 22 button. */
  public static Shape defaultColorShape() {
    return new Rectangle(1, 17, 20, 4);
  }

  /** Returns a mutable copy of the default attributes, ready to be extended by an action. */
  public Map<AttributeKey<?>, Object> copyOfDefaultAttributes() {
    return new HashMap<>(defaultAttributes);
  }

  public static Builder builder(
      DrawingEditor editor, AttributeKey<Color> attributeKey, String labelKey) {
    return new Builder(editor, attributeKey, labelKey);
  }

  /** Builder for {@link ColorButtonSpec}. */
  public static final class Builder {

    private final DrawingEditor editor;
    private final AttributeKey<Color> attributeKey;
    private final String labelKey;
    private List<ColorIcon> swatches = ColorButtonFactory.DEFAULT_COLORS;
    private int columnCount = ColorButtonFactory.DEFAULT_COLORS_COLUMN_COUNT;
    private ResourceBundleUtil labels;
    private final Map<AttributeKey<?>, Object> defaultAttributes = new HashMap<>();
    private Shape colorShape;

    private Builder(DrawingEditor editor, AttributeKey<Color> attributeKey, String labelKey) {
      this.editor = editor;
      this.attributeKey = attributeKey;
      this.labelKey = labelKey;
    }

    public Builder swatches(List<ColorIcon> swatches, int columnCount) {
      this.swatches = swatches;
      this.columnCount = columnCount;
      return this;
    }

    public Builder labels(ResourceBundleUtil labels) {
      this.labels = labels;
      return this;
    }

    public <T> Builder defaultAttribute(AttributeKey<T> key, T value) {
      defaultAttributes.put(key, value);
      return this;
    }

    public Builder defaultAttributes(Map<AttributeKey<?>, Object> attributes) {
      if (attributes != null) {
        defaultAttributes.putAll(attributes);
      }
      return this;
    }

    public Builder colorShape(Shape colorShape) {
      this.colorShape = colorShape;
      return this;
    }

    public ColorButtonSpec build() {
      ResourceBundleUtil l = labels != null ? labels : ResourceBundleUtil.getBundle(DEFAULT_LABELS);
      return new ColorButtonSpec(
          editor, attributeKey, swatches, columnCount, labelKey, l, defaultAttributes, colorShape);
    }
  }
}
