/*
 * @(#)ColorButtonFactory.java
 *
 * Copyright (c) 1996-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.gui.action;

import static org.jhotdraw.draw.AttributeKeys.FILL_COLOR;
import static org.jhotdraw.draw.AttributeKeys.STROKE_COLOR;
import static org.jhotdraw.draw.AttributeKeys.TEXT_COLOR;

import java.awt.Color;
import java.awt.Component;
import java.awt.Rectangle;
import java.awt.color.ColorSpace;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.Action;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JColorChooser;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JToolBar;
import javax.swing.plaf.ColorChooserUI;
import org.jhotdraw.api.app.Disposable;
import org.jhotdraw.color.HSBColorSpace;
import org.jhotdraw.draw.AttributeKey;
import org.jhotdraw.draw.DrawingEditor;
import org.jhotdraw.draw.action.ColorIcon;
import org.jhotdraw.draw.event.SelectionComponentRepainter;
import org.jhotdraw.gui.JComponentPopup;
import org.jhotdraw.gui.JPopupButton;
import org.jhotdraw.utils.util.Images;
import org.jhotdraw.utils.util.Methods;
import org.jhotdraw.utils.util.ResourceBundleUtil;

/**
 * Creates color buttons.
 *
 * <p>Replaces the three copies of the color button code that used to live in {@link ButtonFactory}
 * (editor, selection and drawing variant with 11 telescoping overloads). The variable part is the
 * {@link ColorButtonKind} strategy, the parameters are bundled in a {@link ColorButtonSpec}.
 *
 * <p>The factory is stateless; it uses instance methods so that it can be replaced (e.g. by a
 * subclass or a mock) in tests and applications.
 */
public class ColorButtonFactory {

  private static final Logger LOG = Logger.getLogger(ColorButtonFactory.class.getName());
  private static final String CHOOSER_ICON =
      "/org/jhotdraw/draw/action/images/attribute.color.colorChooser.png";
  private static final String NO_COLOR_KEY = "attribute.color.noColor";
  private static final String COLOR_CHOOSER_KEY = "attribute.color.colorChooser";
  private static final int DEFAULT_SWATCH_SIZE = 14;

  /** Mac OS X 'Apple Color Palette'. This palette has 8 columns. */
  public static final List<ColorIcon> DEFAULT_COLORS;

  static {
    DEFAULT_COLORS = List.of(
        new ColorIcon(0x800000, "Cayenne"),
        new ColorIcon(0x808000, "Asparagus"),
        new ColorIcon(0x008000, "Clover"),
        new ColorIcon(0x008080, "Teal"),
        new ColorIcon(0x000080, "Midnight"),
        new ColorIcon(0x800080, "Plum"),
        new ColorIcon(0x7f7f7f, "Tin"),
        new ColorIcon(0x808080, "Nickel"),
        new ColorIcon(0xff0000, "Maraschino"),
        new ColorIcon(0xffff00, "Lemon"),
        new ColorIcon(0x00ff00, "Spring"),
        new ColorIcon(0x00ffff, "Turquoise"),
        new ColorIcon(0x0000ff, "Blueberry"),
        new ColorIcon(0xff00ff, "Magenta"),
        new ColorIcon(0x666666, "Steel"),
        new ColorIcon(0x999999, "Aluminium"),
        new ColorIcon(0xff6666, "Salmon"),
        new ColorIcon(0xffff66, "Banana"),
        new ColorIcon(0x66ff66, "Flora"),
        new ColorIcon(0x66ffff, "Ice"),
        new ColorIcon(0x6666ff, "Orchid"),
        new ColorIcon(0xff66ff, "Bubblegum"),
        new ColorIcon(0x4c4c4c, "Iron"),
        new ColorIcon(0xb3b3b3, "Magnesium"),
        new ColorIcon(0x804000, "Mocha"),
        new ColorIcon(0x408000, "Fern"),
        new ColorIcon(0x008040, "Moss"),
        new ColorIcon(0x004080, "Ocean"),
        new ColorIcon(0x400080, "Eggplant"),
        new ColorIcon(0x800040, "Maroon"),
        new ColorIcon(0x333333, "Tungsten"),
        new ColorIcon(0xcccccc, "Silver"),
        new ColorIcon(0xff8000, "Tangerine"),
        new ColorIcon(0x80ff00, "Lime"),
        new ColorIcon(0x00ff80, "Sea Foam"),
        new ColorIcon(0x0080ff, "Aqua"),
        new ColorIcon(0x8000ff, "Grape"),
        new ColorIcon(0xff0080, "Strawberry"),
        new ColorIcon(0x191919, "Lead"),
        new ColorIcon(0xe6e6e6, "Mercury"),
        new ColorIcon(0xffcc66, "Cantaloupe"),
        new ColorIcon(0xccff66, "Honeydew"),
        new ColorIcon(0x66ffcc, "Spindrift"),
        new ColorIcon(0x66ccff, "Sky"),
        new ColorIcon(0xcc66ff, "Lavender"),
        new ColorIcon(0xff6fcf, "Carnation"),
        new ColorIcon(0x000000, "Licorice"),
        new ColorIcon(0xffffff, "Snow"));
  }

  public static final int DEFAULT_COLORS_COLUMN_COUNT = 8;

  /**
   * Websave color palette as used by Macromedia Fireworks. This palette has 19 columns. The
   * leftmost column contains a redundant set of color icons to make selection of gray scales and of
   * the primary colors easier.
   */
  public static final List<ColorIcon> WEBSAVE_COLORS;

  static {
    List<ColorIcon> m = new ArrayList<>();
    for (int b = 0; b <= 0xff; b += 0x33) {
      int rgb = (b << 16) | (b << 8) | b;
      m.add(new ColorIcon(rgb));
      for (int r = 0; r <= 0x66; r += 0x33) {
        for (int g = 0; g <= 0xff; g += 0x33) {
          rgb = (r << 16) | (g << 8) | b;
          m.add(new ColorIcon(rgb));
        }
      }
    }
    int[] firstColumn = {0xff0000, 0x00ff00, 0x0000ff, 0xff00ff, 0x00ffff, 0xffff00};
    for (int b = 0x0, i = 0; b <= 0xff; b += 0x33, i++) {
      int rgb = (b << 16) | (b << 8) | b;
      m.add(new ColorIcon(firstColumn[i]));
      for (int r = 0x99; r <= 0xff; r += 0x33) {
        for (int g = 0; g <= 0xff; g += 0x33) {
          rgb = 0xff000000 | (r << 16) | (g << 8) | b;
          m.add(new ColorIcon(rgb, "#" + Integer.toHexString(rgb).substring(2)));
        }
      }
    }
    WEBSAVE_COLORS = Collections.unmodifiableList(m);
  }

  public static final int WEBSAVE_COLORS_COLUMN_COUNT = 19;

  /**
   * HSB color palette with a set of colors chosen based on a physical criteria.
   *
   * <p>
   *
   * <p>This is a 'human friendly' color palette which arranges the color in a way that makes it
   * easy for humans to select the desired color. The colors are ordered in a way which minimizes
   * the color contrast effect in the human visual system.
   *
   * <p>
   *
   * <p>This palette has 12 columns and 10 rows.
   *
   * <p>
   *
   * <p>The topmost row contains a null-color and a gray scale from white to black in 10 percent
   * steps.
   *
   * <p>
   *
   * <p>The remaining rows contain colors taken from the outer hull of the HSB color model:
   *
   * <p>
   *
   * <p>The columns are ordered by hue starting with red - the lowest wavelength - and ending with
   * purple - the highest wavelength. There are 12 different hues, so that all primary colors with
   * their additive complements can be selected.
   *
   * <p>
   *
   * <p>The rows are orderd by brightness with the brightest color at the top (sky) and the darkest
   * color at the bottom (earth). The first 5 rows contain colors with maximal brightness and a
   * saturation ranging form 20% up to 100%. The remaining 4 rows contain colors with maximal
   * saturation and a brightness ranging from 90% to 20% (this also makes for a range from 100% to
   * 20% if the 5th row is taken into account).
   */
  public static final List<ColorIcon> HSB_COLORS;

  public static final int HSB_COLORS_COLUMN_COUNT = 12;

  /**
   * This is the same palette as HSB_COLORS, but all color values are specified in the sRGB color
   * space.
   */
  public static final List<ColorIcon> HSB_COLORS_AS_RGB;

  public static final int HSB_COLORS_AS_RGB_COLUMN_COUNT = 12;

  static {
    ColorSpace grayCS = ColorSpace.getInstance(ColorSpace.CS_GRAY);
    HSBColorSpace hsbCS = HSBColorSpace.getInstance();
    List<ColorIcon> m = new ArrayList<>();
    ResourceBundleUtil labels = ResourceBundleUtil.getBundle("org.jhotdraw.draw.Labels");
    m.add(new ColorIcon(new Color(0, true), labels.getToolTipTextProperty(NO_COLOR_KEY)));
    for (int b = 10; b >= 0; b--) {
      Color c = new Color(grayCS, new float[] {b / 10f}, 1f);
      m.add(new ColorIcon(
          c, labels.getFormatted("attribute.color.grayComponents.toolTipText", b * 10)));
    }
    for (int s = 2; s <= 8; s += 2) {
      for (int h = 0; h < 12; h++) {
        Color c = new Color(hsbCS, new float[] {(h) / 12f, s * 0.1f, 1f}, 1f);
        m.add(new ColorIcon(
            c,
            labels.getFormatted(
                "attribute.color.hsbComponents.toolTipText", h * 360 / 12, s * 10, 100)));
      }
    }
    for (int b = 10; b >= 2; b -= 2) {
      for (int h = 0; h < 12; h++) {
        Color c = new Color(hsbCS, new float[] {(h) / 12f, 1f, b * 0.1f}, 1f);
        m.add(new ColorIcon(
            c,
            labels.getFormatted(
                "attribute.color.hsbComponents.toolTipText", h * 360 / 12, 100, b * 10)));
      }
    }
    HSB_COLORS = Collections.unmodifiableList(m);
    m = new ArrayList<>();
    for (ColorIcon ci : HSB_COLORS) {
      if (ci.getColor() == null) {
        m.add(new ColorIcon(new Color(0, true), labels.getToolTipTextProperty(NO_COLOR_KEY)));
      } else {
        Color c = ci.getColor();
        c = c.getColorSpace() == grayCS
            ? new Color(
                c.getGreen(),
                c.getGreen(),
                c.getGreen(),
                c.getAlpha()) // workaround for rounding error
            : new Color(c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha());
        m.add(new ColorIcon(
            c,
            labels.getFormatted(
                "attribute.color.rgbComponents.toolTipText",
                c.getRed(),
                c.getGreen(),
                c.getBlue())));
      }
    }
    HSB_COLORS_AS_RGB = Collections.unmodifiableList(m);
  }

  /** Adds stroke, fill and text color buttons with the specified palette to the tool bar. */
  public void addColorButtonsTo(
      JToolBar bar, DrawingEditor editor, List<ColorIcon> colors, int columnCount) {
    bar.add(createEditorColorButton(
        editor, STROKE_COLOR, "attribute.strokeColor", colors, columnCount));
    bar.add(
        createEditorColorButton(editor, FILL_COLOR, "attribute.fillColor", colors, columnCount));
    bar.add(
        createEditorColorButton(editor, TEXT_COLOR, "attribute.textColor", colors, columnCount));
  }

  /** Creates an {@link ColorButtonKind#EDITOR} button for the specified palette. */
  public JPopupButton createEditorColorButton(
      DrawingEditor editor,
      AttributeKey<Color> key,
      String labelKey,
      List<ColorIcon> colors,
      int columnCount) {
    return createColorButton(
        ColorButtonSpec.builder(editor, key, labelKey)
            .swatches(colors, columnCount)
            .build(),
        ColorButtonKind.EDITOR);
  }

  /** Creates a color button whose disposables are not tracked by the caller. */
  public JPopupButton createColorButton(ColorButtonSpec spec, ColorButtonKind kind) {
    return createColorButton(spec, kind, new ArrayList<>());
  }

  /**
   * Creates a color button, with an action region (only {@link ColorButtonKind#EDITOR}) and a popup
   * menu with a color palette, a "no color" cell (if the palette has no transparent color) and a
   * "color chooser" entry.
   *
   * @param spec what the button edits and how it looks.
   * @param kind on what the button acts (default attributes, selection or drawing).
   * @param dsp receives every listener/action that must be disposed together with the button.
   */
  public JPopupButton createColorButton(
      ColorButtonSpec spec, ColorButtonKind kind, List<Disposable> dsp) {
    ResourceBundleUtil labels = spec.labels();
    JPopupButton popupButton = new JPopupButton();
    popupButton.setPopupAlpha(1f);
    Action regionAction = kind.regionAction(spec);
    if (regionAction != null) {
      popupButton.setAction(regionAction, new Rectangle(0, 0, 22, 22));
      register(regionAction, dsp);
    }
    popupButton.setColumnCount(spec.columnCount(), false);
    boolean hasNullColor = false;
    String swatchName = labels.getToolTipTextProperty(spec.labelKey());
    for (ColorIcon swatch : spec.swatches()) {
      if (swatch == null) {
        popupButton.add(new JPanel());
      } else {
        hasNullColor |= isTransparent(swatch.getColor());
        addSwatch(popupButton, spec, kind, swatch, swatchName, swatch.getName(), dsp);
      }
    }
    if (!hasNullColor) {
      String noColor = labels.getToolTipTextProperty(NO_COLOR_KEY);
      ColorIcon noColorIcon = new ColorIcon(null, noColor, swatchWidth(spec), swatchHeight(spec));
      addSwatch(popupButton, spec, kind, noColorIcon, noColor, noColor, dsp);
    }
    String chooserText = labels.getToolTipTextProperty(COLOR_CHOOSER_KEY);
    Action chooserAction = kind.chooserAction(spec, chooserText, createChooserIcon());
    chooserAction.putValue(Action.SHORT_DESCRIPTION, chooserText);
    popupButton.add(chooserAction);
    register(chooserAction, dsp);
    labels.configureToolBarButton(popupButton, spec.labelKey());
    installIcon(popupButton, spec, kind);
    dsp.add(new SelectionComponentRepainter(spec.editor(), popupButton));
    return popupButton;
  }

  /**
   * Creates a button which shows a {@link JColorChooser} in its popup menu. The color chooser is
   * created lazily, because creating it takes a lot of time.
   *
   * @param spec what the button edits and how it looks (swatches are ignored).
   * @param kind {@link ColorButtonKind#SELECTION} or {@link ColorButtonKind#DRAWING}.
   * @param chooserUIClass optional ColorChooserUI class with a static {@code createUI} method.
   * @param dsp receives every listener/action that must be disposed together with the button.
   */
  public JPopupButton createColorChooserButton(
      ColorButtonSpec spec, ColorButtonKind kind, Class<?> chooserUIClass, List<Disposable> dsp) {
    if (kind == ColorButtonKind.EDITOR) {
      throw new IllegalArgumentException("Color chooser buttons need SELECTION or DRAWING");
    }
    JPopupButton popupButton = new JPopupButton();
    spec.labels().configureToolBarButton(popupButton, spec.labelKey());
    popupButton.setRequestFocusEnabled(false);
    popupButton.setPopupMenu(new LazyColorChooserPopup(spec, kind, chooserUIClass, dsp));
    popupButton.setPopupAlpha(1.0f); // must be set after we set the popup menu
    installIcon(popupButton, spec, kind);
    dsp.add(new SelectionComponentRepainter(spec.editor(), popupButton));
    return popupButton;
  }

  private static void addSwatch(
      JPopupButton popupButton,
      ColorButtonSpec spec,
      ColorButtonKind kind,
      ColorIcon icon,
      String name,
      String shortDescription,
      List<Disposable> dsp) {
    Map<AttributeKey<?>, Object> attributes = spec.copyOfDefaultAttributes();
    attributes.put(spec.attributeKey(), icon.getColor());
    Action action = kind.swatchAction(spec.editor(), attributes, name, icon);
    action.putValue(Action.SHORT_DESCRIPTION, shortDescription);
    popupButton.add(action);
    register(action, dsp);
  }

  private static void installIcon(
      JPopupButton popupButton, ColorButtonSpec spec, ColorButtonKind kind) {
    Icon icon = kind.buttonIcon(
        spec,
        spec.labels().getLargeIconProperty(spec.labelKey(), ButtonFactory.class).getImage());
    popupButton.setIcon(icon);
    popupButton.setDisabledIcon(icon);
    popupButton.setFocusable(false);
  }

  private static void register(Action action, List<Disposable> dsp) {
    if (action instanceof Disposable disposable) {
      dsp.add(disposable);
    }
  }

  private static boolean isTransparent(Color color) {
    return color == null || color.getAlpha() == 0;
  }

  private static ColorIcon firstSwatch(ColorButtonSpec spec) {
    for (ColorIcon swatch : spec.swatches()) {
      if (swatch != null) {
        return swatch;
      }
    }
    return null;
  }

  private static int swatchWidth(ColorButtonSpec spec) {
    ColorIcon first = firstSwatch(spec);
    return first == null ? DEFAULT_SWATCH_SIZE : first.getIconWidth();
  }

  private static int swatchHeight(ColorButtonSpec spec) {
    ColorIcon first = firstSwatch(spec);
    return first == null ? DEFAULT_SWATCH_SIZE : first.getIconHeight();
  }

  private static ImageIcon createChooserIcon() {
    return new ImageIcon(Images.createImage(ButtonFactory.class, CHOOSER_ICON));
  }

  /** Popup menu that creates its {@link JColorChooser} the first time it is shown. */
  private static final class LazyColorChooserPopup extends JComponentPopup {

    private static final long serialVersionUID = 1L;
    private final transient ColorButtonSpec spec;
    private final ColorButtonKind kind;
    private final Class<?> chooserUIClass;
    private final transient List<Disposable> dsp;
    private JColorChooser colorChooser;

    LazyColorChooserPopup(
        ColorButtonSpec spec, ColorButtonKind kind, Class<?> chooserUIClass, List<Disposable> dsp) {
      this.spec = spec;
      this.kind = kind;
      this.chooserUIClass = chooserUIClass;
      this.dsp = dsp;
    }

    @Override
    public void show(Component invoker, int x, int y) {
      if (colorChooser == null) {
        initialize();
      }
      Color c = kind.currentColor(spec.editor(), spec.attributeKey());
      colorChooser.setColor(c == null ? new Color(0, true) : c);
      super.show(invoker, x, y);
    }

    private void initialize() {
      colorChooser = new JColorChooser();
      colorChooser.setOpaque(true);
      colorChooser.setBackground(Color.WHITE);
      if (chooserUIClass != null) {
        try {
          colorChooser.setUI((ColorChooserUI) Methods.invokeStatic(
              chooserUIClass, "createUI", new Class<?>[] {JComponent.class}, new Object[] {
                colorChooser
              }));
        } catch (NoSuchMethodException ex) {
          LOG.log(Level.WARNING, ex, () -> "Cannot create color chooser UI " + chooserUIClass);
        }
      }
      dsp.add(kind.chooserHandler(spec.editor(), spec.attributeKey(), colorChooser, this));
      add(colorChooser);
    }
  }
}
