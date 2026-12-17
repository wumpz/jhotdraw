/*
 * @(#)DefaultDrawingViewTransferHandler.java
 *
 * Copyright (c) 2007-2010 The authors and contributors of JHotDraw.
 * You may not use, copy or modify this file, except in compliance with the
 * accompanying license terms.
 */
package org.jhotdraw.draw.io;

import static javax.swing.TransferHandler.COPY;
import static javax.swing.TransferHandler.MOVE;
import static javax.swing.TransferHandler.NONE;

import java.awt.Graphics;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DragGestureEvent;
import java.awt.dnd.DragGestureListener;
import java.awt.dnd.DragGestureRecognizer;
import java.awt.dnd.DragSource;
import java.awt.dnd.DragSourceContext;
import java.awt.dnd.DragSourceDragEvent;
import java.awt.dnd.DragSourceDropEvent;
import java.awt.dnd.DragSourceEvent;
import java.awt.dnd.DragSourceListener;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.SwingWorker;
import javax.swing.TransferHandler;
import javax.swing.TransferHandler.TransferSupport;
import javax.swing.undo.AbstractUndoableEdit;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import org.jhotdraw.datatransfer.CompositeTransferable;
import org.jhotdraw.draw.DefaultDrawing;
import org.jhotdraw.draw.Drawing;
import org.jhotdraw.draw.DrawingView;
import org.jhotdraw.draw.event.DrawingEvent;
import org.jhotdraw.draw.event.DrawingListener;
import org.jhotdraw.draw.event.DrawingListenerAdapter;
import org.jhotdraw.draw.figure.Figure;
import org.jhotdraw.utils.util.ResourceBundleUtil;
import org.jhotdraw.utils.util.ReversedList;

/**
 * Delegates Clipboard Actions to the sending JComponent or reroutes to a possible DrawingView that
 * is provided from this component.
 */
public class DefaultDrawingViewTransferHandler extends TransferHandler {

  private static final long serialVersionUID = 1L;

  /**
   * We keep the exported figures in this list, so that we don't need to rely on figure selection,
   * when method exportDone is called.
   */
  private HashSet<Figure> exportedFigures;

  public DefaultDrawingViewTransferHandler() {}

  @Override
  public boolean importData(JComponent comp, Transferable t) {
    return importData(comp, t, new HashSet<>(), null);
  }

  @Override
  public boolean importData(TransferSupport support) {
    return importData(
        (JComponent) support.getComponent(),
        support.getTransferable(),
        new HashSet<>(),
        support.getDropLocation() == null ? null : support.getDropLocation().getDropPoint());
  }

  public DrawingView extractDrawingView(JComponent component) {
    if (component instanceof DrawingViewProvider provider) {
      return provider.getDrawingView();
    } else if (component instanceof DrawingView drawingView) {
      return drawingView;
    }
    return null;
  }

  /**
   * Imports data and stores the transferred figures into the supplied transferFigures collection.
   */
  @SuppressWarnings("unchecked")
  protected boolean importData(
      final JComponent comp,
      Transferable t,
      final HashSet<Figure> transferFigures,
      final Point dropPoint) {
    boolean retValue;
    DrawingView view = extractDrawingView(comp);
    if (view != null) {
      final Drawing drawing = view.getDrawing();
      final Drawing dummyDrawing = new DefaultDrawing();
      if (drawing.getInputFormats() == null || drawing.getInputFormats().size() == 0) {
        retValue = false;
      } else {
        retValue = false;
        try {
          DataFlavor[] transferFlavors = t.getTransferDataFlavors();
          // Workaround for Mac OS X:
          // The Apple JVM messes up the sequence of the data flavors.
          if (System.getProperty("os.name").toLowerCase().startsWith("mac")) {
            // Search for a suitable input format
            SearchLoop:
            for (InputFormat format : drawing.getInputFormats()) {
              for (DataFlavor flavor : transferFlavors) {
                if (format.isDataFlavorSupported(flavor)) {
                  List<Figure> existingFigures = new ArrayList<>(drawing.getChildren());
                  try {
                    format.read(t, dummyDrawing, false);
                    final List<Figure> importedFigures =
                        new ArrayList<>(dummyDrawing.getChildren());
                    importedFigures.removeAll(existingFigures);
                    if (!preprocessFiguresToInsert(importedFigures)) {
                      // Veto due to false from preprocess method
                      break SearchLoop;
                    }
                    drawing.addAll(importedFigures);
                    importDataSuccess(importedFigures);
                    view.clearSelection();
                    view.addToSelection(importedFigures);
                    transferFigures.addAll(importedFigures);
                    moveToDropPoint(comp, transferFigures, dropPoint);
                    drawing.fireUndoableEditHappened(new AbstractUndoableEdit() {
                      private static final long serialVersionUID = 1L;

                      @Override
                      public String getPresentationName() {
                        ResourceBundleUtil labels =
                            ResourceBundleUtil.getBundle("org.jhotdraw.draw.Labels");
                        return labels.getString("edit.paste.text");
                      }

                      @Override
                      public void undo() throws CannotUndoException {
                        super.undo();
                        drawing.removeAll(importedFigures);
                      }

                      @Override
                      public void redo() throws CannotRedoException {
                        super.redo();
                        drawing.addAll(importedFigures);
                      }
                    });
                    retValue = true;
                    break SearchLoop;
                  } catch (IOException e) {
                    e.printStackTrace();
                    // failed to read transferalbe, try with next InputFormat
                  }
                }
              }
            }
          } else {
            // Search for a suitable input format
            SearchLoop:
            for (DataFlavor flavor : transferFlavors) {
              for (InputFormat format : drawing.getInputFormats()) {
                if (format.isDataFlavorSupported(flavor)) {
                  List<Figure> existingFigures = new ArrayList<>(drawing.getChildren());
                  try {
                    format.read(t, dummyDrawing, false);
                    final List<Figure> importedFigures =
                        new ArrayList<>(dummyDrawing.getChildren());
                    importedFigures.removeAll(existingFigures);
                    if (!preprocessFiguresToInsert(importedFigures)) {
                      // Veto due to false from preprocess method
                      break SearchLoop;
                    }
                    drawing.addAll(importedFigures);
                    importDataSuccess(importedFigures);

                    view.clearSelection();
                    view.addToSelection(importedFigures);
                    transferFigures.addAll(importedFigures);
                    moveToDropPoint(comp, transferFigures, dropPoint);
                    drawing.fireUndoableEditHappened(new AbstractUndoableEdit() {
                      private static final long serialVersionUID = 1L;

                      @Override
                      public String getPresentationName() {
                        ResourceBundleUtil labels =
                            ResourceBundleUtil.getBundle("org.jhotdraw.draw.Labels");
                        return labels.getString("edit.paste.text");
                      }

                      @Override
                      public void undo() throws CannotUndoException {
                        super.undo();
                        drawing.removeAll(importedFigures);
                      }

                      @Override
                      public void redo() throws CannotRedoException {
                        super.redo();
                        drawing.addAll(importedFigures);
                      }
                    });
                    retValue = true;
                    break SearchLoop;
                  } catch (IOException e) {
                    e.printStackTrace();
                    // failed to read transferalbe, try with next InputFormat
                  }
                }
              }
            }
          }
          // No input format found? Lets see if we got files - we
          // can handle these
          if (retValue == false && t.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
            final java.util.List<File> files =
                (java.util.List<File>) t.getTransferData(DataFlavor.javaFileListFlavor);
            retValue = true;
            final List<Figure> existingFigures = new ArrayList<>(drawing.getChildren());
            view.getEditor().setEnabled(false);
            new SwingWorker<List<Figure>, Figure>() {
              @Override
              protected List<Figure> doInBackground() throws Exception {
                for (File file : files) {
                  FileFormatLoop:
                  for (InputFormat format : drawing.getInputFormats()) {
                    if (file.isFile() && format.getFileFilter().accept(file)) {
                      format.read(file.toURI(), drawing, false);
                    }
                  }
                }
                return new ArrayList<>(drawing.getChildren());
              }

              @Override
              protected void done() {
                try {
                  List<Figure> importedFigures = get();
                  importedFigures.removeAll(existingFigures);
                  if (importedFigures.size() > 0) {
                    view.clearSelection();
                    view.addToSelection(importedFigures);
                    transferFigures.addAll(importedFigures);
                    moveToDropPoint(comp, transferFigures, dropPoint);
                    drawing.fireUndoableEditHappened(new AbstractUndoableEdit() {
                      private static final long serialVersionUID = 1L;

                      @Override
                      public String getPresentationName() {
                        ResourceBundleUtil labels =
                            ResourceBundleUtil.getBundle("org.jhotdraw.draw.Labels");
                        return labels.getString("edit.paste.text");
                      }

                      @Override
                      public void undo() throws CannotUndoException {
                        super.undo();
                        drawing.removeAll(importedFigures);
                      }

                      @Override
                      public void redo() throws CannotRedoException {
                        super.redo();
                        drawing.addAll(importedFigures);
                      }
                    });
                  }

                  view.getEditor().setEnabled(true);
                } catch (InterruptedException | ExecutionException ex) {
                  Logger.getLogger(DefaultDrawingViewTransferHandler.class.getName())
                      .log(Level.SEVERE, null, ex);
                }
              }
            }.execute();
          }
        } catch (Throwable e) {
          e.printStackTrace();
        }
      }
    } else {
      retValue = super.importData(comp, t);
    }
    return retValue;
  }

  /**
   * preprocess figures from clipboard.
   *
   * @return true then import should proceed, false insert should be blocked
   */
  protected boolean preprocessFiguresToInsert(List<Figure> figures) {
    return true;
  }

  protected void moveToDropPoint(
      JComponent component, HashSet<Figure> transferFigures, Point dropPoint) {
    if (dropPoint == null) {
      // This ugly code sequence is needed to ensure that the drawing view
      // repaints the area which contains the dropped figures.
      for (Figure fig : transferFigures) {
        fig.willChange();
        fig.changed();
      }
    } else {
      final DrawingView view = extractDrawingView(component);
      Point2D.Double drawingDropPoint = view.viewToDrawing(dropPoint);
      // Set<Figure> transferFigures = view.getSelectedFigures();
      Rectangle2D.Double drawingArea = null;
      for (Figure fig : transferFigures) {
        if (drawingArea == null) {
          drawingArea = fig.getDrawingArea();
        } else {
          drawingArea.add(fig.getDrawingArea());
        }
      }
      if (drawingArea != null) {
        AffineTransform t = new AffineTransform();
        t.translate(-drawingArea.x, -drawingArea.y);
        t.translate(drawingDropPoint.x, drawingDropPoint.y);
        // XXX - instead of centering, we have to translate by the drag image offset here
        t.translate(drawingArea.width / -2d, drawingArea.height / -2d);
        for (Figure fig : transferFigures) {
          fig.willChange();
          fig.transform(t);
          fig.changed();
        }
      }
    }
  }

  @Override
  public int getSourceActions(JComponent c) {
    int retValue;
    DrawingView view = extractDrawingView(c);
    if (view != null) {
      retValue = (view.getDrawing().getOutputFormats().size() > 0 && view.getSelectionCount() > 0)
          ? COPY | MOVE
          : NONE;
    } else {
      retValue = super.getSourceActions(c);
    }
    return retValue;
  }

  @Override
  protected Transferable createTransferable(JComponent c) {
    Transferable retValue;
    DrawingView view = extractDrawingView(c);
    if (view != null) {
      retValue = createTransferable(view, view.getSelectedFigures());
    } else {
      retValue = super.createTransferable(c);
    }
    return retValue;
  }

  protected Transferable createTransferable(
      DrawingView view, java.util.Set<Figure> transferFigures) {
    Transferable retValue;
    Drawing drawing = view.getDrawing();
    exportedFigures = null;
    if (drawing.getOutputFormats() == null || drawing.getOutputFormats().size() == 0) {
      retValue = null;
    } else {
      java.util.List<Figure> toBeCopied = drawing.sort(transferFigures);
      if (toBeCopied.size() > 0) {
        try {
          CompositeTransferable transfer = new CompositeTransferable();
          for (OutputFormat format : drawing.getOutputFormats()) {
            Transferable t = format.createTransferable(drawing, toBeCopied, view.getScaleFactor());
            if (!transfer.isDataFlavorSupported(t.getTransferDataFlavors()[0])) {
              transfer.add(t);
            }
          }
          exportedFigures = new HashSet<>(transferFigures);
          retValue = transfer;
        } catch (IOException e) {
          e.printStackTrace();
          retValue = null;
        }
      } else {
        retValue = null;
      }
    }
    return retValue;
  }

  @Override
  protected void exportDone(JComponent source, Transferable data, int action) {
    final DrawingView view = extractDrawingView(source);
    if (view != null) {
      final Drawing drawing = view.getDrawing();
      if (action == MOVE) {
        final List<DrawingEvent> deletionEvents = new ArrayList<>();
        final List<Figure> selectedFigures =
            (exportedFigures == null) ? Collections.emptyList() : new ArrayList<>(exportedFigures);
        // Abort, if not all of the selected figures may be removed from the
        // drawing
        for (Figure f : selectedFigures) {
          if (!f.isRemovable()) {
            source.getToolkit().beep();
            return;
          }
        }
        // view.clearSelection();
        DrawingListener removeListener = new DrawingListenerAdapter() {
          @Override
          public void figureAdded(DrawingEvent e) {}

          @Override
          public void figureRemoved(DrawingEvent evt) {
            deletionEvents.add(0, evt);
          }
        };
        drawing.addDrawingListener(removeListener);
        drawing.removeAll(selectedFigures);
        drawing.removeDrawingListener(removeListener);
        drawing.removeAll(selectedFigures);
        drawing.fireUndoableEditHappened(new AbstractUndoableEdit() {
          private static final long serialVersionUID = 1L;

          @Override
          public String getPresentationName() {
            ResourceBundleUtil labels = ResourceBundleUtil.getBundle("org.jhotdraw.draw.Labels");
            return labels.getString("edit.delete.text");
          }

          @Override
          public void undo() throws CannotUndoException {
            super.undo();
            view.clearSelection();
            for (DrawingEvent evt : deletionEvents) {
              drawing.add(evt.getFigureIndex(), evt.getFigure());
            }
            view.addToSelection(selectedFigures);
          }

          @Override
          public void redo() throws CannotRedoException {
            super.redo();
            for (DrawingEvent evt : new ReversedList<>(deletionEvents)) {
              drawing.remove(evt.getFigure());
            }
          }
        });
      }
    } else {
      super.exportDone(source, data, action);
    }
    exportedFigures = null;
  }

  @Override
  public void exportAsDrag(JComponent comp, InputEvent e, int action) {
    final DrawingView view = extractDrawingView(comp);
    if (view != null) {
      HashSet<Figure> transferFigures = new HashSet<>();
      MouseEvent me = (MouseEvent) e;
      Figure f = view.findFigure(me.getPoint());
      if (view.getSelectedFigures().contains(f)) {
        transferFigures.addAll(view.getSelectedFigures());
      } else {
        transferFigures.add(f);
      }
      Rectangle2D.Double drawingArea = null;
      for (Figure fig : transferFigures) {
        if (drawingArea == null) {
          drawingArea = fig.getDrawingArea();
        } else {
          drawingArea.add(fig.getDrawingArea());
        }
      }
      Rectangle viewArea = view.drawingToView(drawingArea);
      Point imageOffset = me.getPoint();
      imageOffset.x = viewArea.x - imageOffset.x;
      imageOffset.y = viewArea.y - imageOffset.y;
      int srcActions = getSourceActions(comp);
      SwingDragGestureRecognizer recognizer = new SwingDragGestureRecognizer(
          new DragHandler(createTransferable(view, transferFigures), imageOffset));
      recognizer.gestured(comp, me, srcActions, action);
      // XXX - What kind of drag gesture can we support for this??
    } else {
      super.exportAsDrag(comp, e, action);
    }
  }

  @Override
  public Icon getVisualRepresentation(Transferable t) {
    Image image = null;
    try {
      image = (Image) t.getTransferData(DataFlavor.imageFlavor);
    } catch (IOException | UnsupportedFlavorException ex) {
      ex.printStackTrace();
    }
    return (image == null) ? null : new ImageIcon(image);
  }

  @Override
  public boolean canImport(JComponent comp, DataFlavor[] transferFlavors) {
    boolean retValue;
    final DrawingView view = extractDrawingView(comp);
    if (view != null) {
      Drawing drawing = view.getDrawing();
      // Search for a suitable input format
      retValue = false;
      SearchLoop:
      for (InputFormat format : drawing.getInputFormats()) {
        for (DataFlavor flavor : transferFlavors) {
          if (flavor.isFlavorJavaFileListType() || format.isDataFlavorSupported(flavor)) {
            retValue = true;
            break SearchLoop;
          }
        }
      }
    } else {
      retValue = super.canImport(comp, transferFlavors);
    }
    return retValue;
  }

  /**
   * Called after successful figure transfer.
   * @param importedFigures
   */
  public void importDataSuccess(List<Figure> importedFigures) {}

  /**
   * This is the default drag handler for drag and drop operations that use the <code>
   * TransferHandler</code>.
   */
  private static class DragHandler implements DragGestureListener, DragSourceListener {

    private boolean scrolls;
    private Transferable transferable;
    private Point imageOffset;

    public DragHandler(Transferable t, Point imageOffset) {
      transferable = t;
      this.imageOffset = imageOffset;
    }

    // --- DragGestureListener methods -----------------------------------
    /** a Drag gesture has been recognized */
    @Override
    public void dragGestureRecognized(DragGestureEvent dge) {
      JComponent c = (JComponent) dge.getComponent();
      DefaultDrawingViewTransferHandler th =
          (DefaultDrawingViewTransferHandler) c.getTransferHandler();
      Transferable t = transferable;
      if (t != null) {
        scrolls = c.getAutoscrolls();
        c.setAutoscrolls(false);
        try {
          //                    dge.startDrag(null, t, this);
          Icon icon = th.getVisualRepresentation(t);
          Image dragImage;
          if (icon instanceof ImageIcon imageIcon) {
            dragImage = imageIcon.getImage();
          } else {
            dragImage = new BufferedImage(
                icon.getIconWidth(), icon.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics g = ((BufferedImage) dragImage).createGraphics();
            icon.paintIcon(c, g, 0, 0);
            g.dispose();
          }
          dge.startDrag(null, dragImage, imageOffset, t, this);
          return;
        } catch (RuntimeException re) {
          c.setAutoscrolls(scrolls);
        }
      }
      th.exportDone(c, t, NONE);
    }

    // --- DragSourceListener methods -----------------------------------
    /** as the hotspot enters a platform dependent drop site */
    @Override
    public void dragEnter(DragSourceDragEvent dsde) {}

    /** as the hotspot moves over a platform dependent drop site */
    @Override
    public void dragOver(DragSourceDragEvent dsde) {}

    /** as the hotspot exits a platform dependent drop site */
    @Override
    public void dragExit(DragSourceEvent dsde) {}

    /** as the operation completes */
    @Override
    public void dragDropEnd(DragSourceDropEvent dsde) {
      DragSourceContext dsc = dsde.getDragSourceContext();
      JComponent c = (JComponent) dsc.getComponent();
      DefaultDrawingViewTransferHandler th =
          (DefaultDrawingViewTransferHandler) c.getTransferHandler();
      if (dsde.getDropSuccess()) {
        th.exportDone(c, dsc.getTransferable(), dsde.getDropAction());
      } else {
        th.exportDone(c, dsc.getTransferable(), NONE);
      }
      c.setAutoscrolls(scrolls);
    }

    @Override
    public void dropActionChanged(DragSourceDragEvent dsde) {}
  }

  private static class SwingDragGestureRecognizer extends DragGestureRecognizer {

    private static final long serialVersionUID = 1L;

    SwingDragGestureRecognizer(DragGestureListener dgl) {
      super(DragSource.getDefaultDragSource(), null, NONE, dgl);
    }

    void gestured(JComponent c, MouseEvent e, int srcActions, int action) {
      setComponent(c);
      setSourceActions(srcActions);
      appendEvent(e);
      fireDragGestureRecognized(action, e.getPoint());
    }

    /** register this DragGestureRecognizer's Listeners with the Component */
    @Override
    protected void registerListeners() {}

    /**
     * unregister this DragGestureRecognizer's Listeners with the Component
     *
     * <p>subclasses must override this method
     */
    @Override
    protected void unregisterListeners() {}
  }
}
