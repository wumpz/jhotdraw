/*
 * @(#)ZoomButtonFactory.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import javax.swing.AbstractButton;
import org.jhotdraw.draw.DrawingEditor;
import org.jhotdraw.draw.DrawingView;
import org.jhotdraw.draw.action.ZoomAction;
import org.jhotdraw.draw.action.ZoomEditorAction;
import org.jhotdraw.gui.JPopupButton;
import org.jhotdraw.utils.util.ResourceBundleUtil;

/** Creates zoom buttons for a DrawingEditor or a single DrawingView. */
public class ZoomButtonFactory {

  private static final String DEFAULT_ZOOM_TEXT = "100 %";

  public AbstractButton createZoomButton(final DrawingEditor editor) {
    final JPopupButton zoomPopupButton = createPopupButton();
    if (editor.getDrawingViews().isEmpty()) {
      zoomPopupButton.setText(DEFAULT_ZOOM_TEXT);
    } else {
      zoomPopupButton.setText(zoomText(editor.getDrawingViews().iterator().next()));
    }
    editor.addPropertyChangeListener(evt -> {
      if (DrawingEditor.ACTIVE_VIEW_PROPERTY.equals(evt.getPropertyName())) {
        zoomPopupButton.setText(
            evt.getNewValue() == null ? DEFAULT_ZOOM_TEXT : zoomText(editor.getActiveView()));
      }
    });
    double[] factors = {16, 8, 5, 4, 3, 2, 1.5, 1.25, 1, 0.75, 0.5, 0.25, 0.10};
    for (double factor : factors) {
      zoomPopupButton.add(new ZoomEditorAction(editor, factor, zoomPopupButton) {
        private static final long serialVersionUID = 1L;

        @Override
        public void actionPerformed(java.awt.event.ActionEvent e) {
          super.actionPerformed(e);
          zoomPopupButton.setText(zoomText(editor.getActiveView()));
        }
      });
    }
    return zoomPopupButton;
  }

  public AbstractButton createZoomButton(DrawingView view) {
    return createZoomButton(view, new double[] {5, 4, 3, 2, 1.5, 1.25, 1, 0.75, 0.5, 0.25, 0.10});
  }

  public AbstractButton createZoomButton(final DrawingView view, double[] factors) {
    final JPopupButton zoomPopupButton = createPopupButton();
    zoomPopupButton.setText(zoomText(view));
    view.addPropertyChangeListener(evt -> {
      if ("scaleFactor".equals(evt.getPropertyName())) {
        zoomPopupButton.setText(zoomText(view));
      }
    });
    for (double factor : factors) {
      zoomPopupButton.add(new ZoomAction(view, factor, zoomPopupButton) {
        private static final long serialVersionUID = 1L;

        @Override
        public void actionPerformed(java.awt.event.ActionEvent e) {
          super.actionPerformed(e);
          zoomPopupButton.setText(zoomText(view));
        }
      });
    }
    return zoomPopupButton;
  }

  private static JPopupButton createPopupButton() {
    ResourceBundleUtil labels = ResourceBundleUtil.getBundle(ColorButtonSpec.DEFAULT_LABELS);
    JPopupButton zoomPopupButton = new JPopupButton();
    labels.configureToolBarButton(zoomPopupButton, "view.zoomFactor");
    zoomPopupButton.setFocusable(false);
    return zoomPopupButton;
  }

  static String zoomText(DrawingView view) {
    return (int) (view.getScaleFactor() * 100) + " %";
  }
}
