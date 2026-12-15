/*
 * @(#)ColorButtonKind.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import java.awt.Color;
import java.awt.Image;
import java.util.Map;
import javax.swing.Action;
import javax.swing.Icon;
import javax.swing.JColorChooser;
import javax.swing.JPopupMenu;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.draw.AttributeKey;
import org.jhotdraw.draw.DrawingEditor;
import org.jhotdraw.draw.DrawingView;
import org.jhotdraw.draw.action.AttributeAction;
import org.jhotdraw.draw.action.DefaultAttributeAction;
import org.jhotdraw.draw.action.DrawingAttributeAction;
import org.jhotdraw.draw.action.DrawingColorChooserAction;
import org.jhotdraw.draw.action.DrawingColorChooserHandler;
import org.jhotdraw.draw.action.DrawingColorIcon;
import org.jhotdraw.draw.action.EditorColorChooserAction;
import org.jhotdraw.draw.action.EditorColorIcon;
import org.jhotdraw.draw.action.SelectionColorChooserAction;
import org.jhotdraw.draw.action.SelectionColorChooserHandler;
import org.jhotdraw.draw.action.SelectionColorIcon;

/**
 * Strategy that defines on what a color button acts. Everything that differed between the three
 * former copies of the color button code ({@code createEditorColorButton}, {@code
 * createSelectionColorButton}, {@code createDrawingColorButton}) is expressed here; the rest is a
 * single implementation in {@link ColorButtonFactory}.
 *
 * <ul>
 *   <li>{@link #EDITOR} – works like the color button in Microsoft Office: the action region applies
 *       the default color of the editor, the popup changes the default color and the selection.
 *   <li>{@link #SELECTION} – works like the color button in Adobe Fireworks: the icon shows the color
 *       of the selected figures.
 *   <li>{@link #DRAWING} – acts on the attributes of the Drawing of the active view.
 * </ul>
 */
public enum ColorButtonKind {
  EDITOR {
    @Override
    public Action swatchAction(
        DrawingEditor editor, Map<AttributeKey<?>, Object> attributes, String name, Icon icon) {
      AttributeAction a = new AttributeAction(editor, attributes, name, icon);
      a.setUpdateEnabledState(false);
      return a;
    }

    @Override
    public Action chooserAction(ColorButtonSpec spec, String name, Icon icon) {
      return new EditorColorChooserAction(
          spec.editor(), spec.attributeKey(), name, icon, spec.copyOfDefaultAttributes());
    }

    @Override
    public Icon buttonIcon(ColorButtonSpec spec, Image image) {
      return new EditorColorIcon(spec.editor(), spec.attributeKey(), image, spec.colorShape());
    }

    @Override
    public Action regionAction(ColorButtonSpec spec) {
      return new DefaultAttributeAction(
          spec.editor(), spec.attributeKey(), spec.copyOfDefaultAttributes()) {
        private static final long serialVersionUID = 1L;

        @Override
        protected void updateEnabledState() {
          // don't take selection size into account to allow still setting default colors
          setEnabled(getView() != null && getView().isEnabled());
        }
      };
    }

    @Override
    public Color currentColor(DrawingEditor editor, AttributeKey<Color> key) {
      return editor.getDefaultAttribute(key);
    }

    @Override
    public Disposable chooserHandler(
        DrawingEditor editor, AttributeKey<Color> key, JColorChooser chooser, JPopupMenu popup) {
      throw new UnsupportedOperationException(
          "Color chooser buttons are only supported for SELECTION and DRAWING");
    }
  },

  SELECTION {
    @Override
    public Action swatchAction(
        DrawingEditor editor, Map<AttributeKey<?>, Object> attributes, String name, Icon icon) {
      AttributeAction a = new AttributeAction(editor, attributes, name, icon);
      a.setUpdateEnabledState(false);
      return a;
    }

    @Override
    public Action chooserAction(ColorButtonSpec spec, String name, Icon icon) {
      return new SelectionColorChooserAction(
          spec.editor(), spec.attributeKey(), name, icon, spec.copyOfDefaultAttributes());
    }

    @Override
    public Icon buttonIcon(ColorButtonSpec spec, Image image) {
      return new SelectionColorIcon(spec.editor(), spec.attributeKey(), image, spec.colorShape());
    }

    @Override
    public Action regionAction(ColorButtonSpec spec) {
      return null;
    }

    @Override
    public Color currentColor(DrawingEditor editor, AttributeKey<Color> key) {
      DrawingView view = editor.getActiveView();
      if (view != null && view.getSelectionCount() > 0) {
        return view.getSelectedFigures().iterator().next().attr().get(key);
      }
      return editor.getDefaultAttribute(key);
    }

    @Override
    public Disposable chooserHandler(
        DrawingEditor editor, AttributeKey<Color> key, JColorChooser chooser, JPopupMenu popup) {
      return new SelectionColorChooserHandler(editor, key, chooser, popup);
    }
  },

  DRAWING {
    @Override
    public Action swatchAction(
        DrawingEditor editor, Map<AttributeKey<?>, Object> attributes, String name, Icon icon) {
      DrawingAttributeAction a = new DrawingAttributeAction(editor, attributes, name, icon);
      a.setUpdateEnabledState(false);
      return a;
    }

    @Override
    public Action chooserAction(ColorButtonSpec spec, String name, Icon icon) {
      return new DrawingColorChooserAction(
          spec.editor(), spec.attributeKey(), name, icon, spec.copyOfDefaultAttributes());
    }

    @Override
    public Icon buttonIcon(ColorButtonSpec spec, Image image) {
      return new DrawingColorIcon(spec.editor(), spec.attributeKey(), image, spec.colorShape());
    }

    @Override
    public Action regionAction(ColorButtonSpec spec) {
      return null;
    }

    @Override
    public Color currentColor(DrawingEditor editor, AttributeKey<Color> key) {
      DrawingView view = editor.getActiveView();
      if (view != null) {
        return view.getDrawing().attr().get(key);
      }
      return editor.getDefaultAttribute(key);
    }

    @Override
    public Disposable chooserHandler(
        DrawingEditor editor, AttributeKey<Color> key, JColorChooser chooser, JPopupMenu popup) {
      return new DrawingColorChooserHandler(editor, key, chooser, popup);
    }
  };

  /** Creates the action of one palette cell. The action must not track the enabled state. */
  public abstract Action swatchAction(
      DrawingEditor editor, Map<AttributeKey<?>, Object> attributes, String name, Icon icon);

  /** Creates the "color chooser..." action at the end of the palette. */
  public abstract Action chooserAction(ColorButtonSpec spec, String name, Icon icon);

  /** Creates the icon of the button, which displays the current color. */
  public abstract Icon buttonIcon(ColorButtonSpec spec, Image image);

  /**
   * Creates the action that is triggered by clicking on the button itself (not on the popup
   * arrow), or {@code null} if a click only opens the popup.
   */
  public abstract Action regionAction(ColorButtonSpec spec);

  /** Returns the color that a color chooser should initially display. */
  public abstract Color currentColor(DrawingEditor editor, AttributeKey<Color> key);

  /** Creates the handler that connects a {@link JColorChooser} to the edited object. */
  public abstract Disposable chooserHandler(
      DrawingEditor editor, AttributeKey<Color> key, JColorChooser chooser, JPopupMenu popup);
}
