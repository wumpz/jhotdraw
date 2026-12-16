/*
 * @(#)ColorButtonSpecTest.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.jhotdraw.draw.AttributeKeys.FILL_COLOR;
import static org.jhotdraw.draw.AttributeKeys.STROKE_COLOR;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jhotdraw.draw.AttributeKey;
import org.jhotdraw.draw.action.ColorIcon;
import org.junit.jupiter.api.Test;

class ColorButtonSpecTest {

  @Test
  void builderAppliesDefaults() {
    ColorButtonSpec spec =
        ColorButtonSpec.builder(null, FILL_COLOR, "attribute.fillColor").build();

    assertThat(spec.swatches()).isEqualTo(ColorButtonFactory.DEFAULT_COLORS);
    assertThat(spec.columnCount()).isEqualTo(ColorButtonFactory.DEFAULT_COLORS_COLUMN_COUNT);
    assertThat(spec.labels()).isNotNull();
    assertThat(spec.defaultAttributes()).isEmpty();
    assertThat(spec.colorShape()).isEqualTo(new Rectangle(1, 17, 20, 4));
  }

  @Test
  void acceptsNullSwatchesAndNullAttributeValues() {
    List<ColorIcon> swatches = new ArrayList<>();
    swatches.add(new ColorIcon(Color.RED, "red"));
    swatches.add(null);

    ColorButtonSpec spec = ColorButtonSpec.builder(null, FILL_COLOR, "attribute.fillColor")
        .swatches(swatches, 2)
        .defaultAttribute(STROKE_COLOR, null)
        .build();

    assertThat(spec.swatches()).hasSize(2).containsNull();
    assertThat(spec.defaultAttributes()).containsEntry(STROKE_COLOR, null);
  }

  @Test
  void isImmutableAndDefensivelyCopied() {
    Map<AttributeKey<?>, Object> source = new HashMap<>();
    ColorButtonSpec spec = ColorButtonSpec.builder(null, FILL_COLOR, "attribute.fillColor")
        .defaultAttributes(source)
        .build();
    source.put(STROKE_COLOR, null);

    Map<AttributeKey<?>, Object> stored = spec.defaultAttributes();
    assertThat(stored).isEmpty();
    assertThatThrownBy(() -> stored.put(STROKE_COLOR, null))
        .isInstanceOf(UnsupportedOperationException.class);
    // the copy handed to actions must be mutable
    spec.copyOfDefaultAttributes().put(FILL_COLOR, Color.RED);
  }

  @Test
  void rejectsMissingAttributeKey() {
    ColorButtonSpec.Builder builder = ColorButtonSpec.builder(null, null, "x");
    assertThatThrownBy(builder::build).isInstanceOf(NullPointerException.class);
  }
}
