/*
 * @(#)ZoomButtonFactoryTest.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.event.ActionEvent;
import javax.swing.AbstractButton;
import javax.swing.Action;
import javax.swing.JMenuItem;
import org.jhotdraw.draw.DefaultDrawing;
import org.jhotdraw.draw.DefaultDrawingView;
import org.jhotdraw.editor.DefaultDrawingEditor;
import org.jhotdraw.gui.JPopupButton;
import org.junit.jupiter.api.Test;

/** Tests the zoom buttons that were split out of ButtonFactory into ZoomButtonFactory. */
class ZoomButtonFactoryTest {

  static {
    System.setProperty("java.awt.headless", "true");
  }

  private final ZoomButtonFactory factory = new ZoomButtonFactory();

  private static DefaultDrawingView newView() {
    DefaultDrawingView view = new DefaultDrawingView();
    view.setDrawing(new DefaultDrawing());
    return view;
  }

  private static void click(AbstractButton button, int index) {
    JPopupButton popup = (JPopupButton) button;
    Action action = ((JMenuItem) popup.getPopupMenu().getComponent(index)).getAction();
    action.actionPerformed(new ActionEvent(button, 0, null));
  }

  @Test
  void editorButtonShowsDefaultTextWithoutViews() {
    AbstractButton button = factory.createZoomButton(new DefaultDrawingEditor());

    assertThat(button.getText()).isEqualTo("100 %");
    assertThat(((JPopupButton) button).getPopupMenu().getComponentCount()).isEqualTo(13);
  }

  @Test
  void editorButtonZoomsAndFollowsActiveView() {
    DefaultDrawingEditor editor = new DefaultDrawingEditor();
    DefaultDrawingView view = newView();
    editor.add(view);
    AbstractButton button = factory.createZoomButton(editor);

    editor.setActiveView(view);
    // factor 2 is the 6th entry: 16, 8, 5, 4, 3, 2, ...
    click(button, 5);

    assertThat(view.getScaleFactor()).isEqualTo(2d);
    assertThat(button.getText()).isEqualTo("200 %");

    editor.setActiveView(null);
    assertThat(button.getText()).isEqualTo("100 %");
  }

  @Test
  void viewButtonUsesGivenFactorsAndTracksScaleFactor() {
    DefaultDrawingView view = newView();
    AbstractButton button = factory.createZoomButton(view, new double[] {0.5, 3});

    assertThat(((JPopupButton) button).getPopupMenu().getComponentCount()).isEqualTo(2);
    click(button, 1);
    assertThat(view.getScaleFactor()).isEqualTo(3d);
    assertThat(button.getText()).isEqualTo("300 %");

    view.setScaleFactor(0.25);
    assertThat(button.getText()).isEqualTo("25 %");
  }

  @Test
  void viewButtonHasElevenDefaultFactors() {
    AbstractButton button = factory.createZoomButton(newView());

    assertThat(((JPopupButton) button).getPopupMenu().getComponentCount()).isEqualTo(11);
    assertThat(button.getText()).isEqualTo("100 %");
  }
}
