/*
 * Copyright (C) 2023 JHotDraw.
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA 02110-1301  USA
 */
package org.jhotdraw.draw.figure;

/**
 * This figure can be rotated by angle.
 *
 * @author tw
 */
public interface Rotation {
  double getAngle();

  void setAngle(double angle);

  default void allowSettingAngle(boolean allow) {}

  default boolean isAllowedToSetAngle() {
    return true;
  }

  /**
   * something like a roation cross to visuablize the angle
   * @param show
   */
  default void showGraphicalRotationHint(boolean show) {}

  /**
   * For some elements the rotation value may not be stored. If we rotate a Polygon,
   * then the coordinates are transformed using an affine transformation. So the rotated
   * geometry is stored. If a rotation is restored then the already rotated geometry is
   * rotated again. So this method should be used by the storing mechanism.
   */
  default boolean storeRotation() {
    return true;
  }
}
