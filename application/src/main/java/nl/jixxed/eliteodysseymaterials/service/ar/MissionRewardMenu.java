/*
 * Copyright (c) 2026 Jixxed
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */


package nl.jixxed.eliteodysseymaterials.service.ar;

import lombok.Getter;

/**
 * Geometry of the mission board list. All constants are pixels on a 2560x1440 screen.
 * The board is a centered 16:9 area on other aspect ratios.
 */
public class MissionRewardMenu {
    private static final double BASE_WIDTH = 2560D;
    private static final double BASE_HEIGHT = 1440D;

    //list viewport
    private static final double LIST_LEFT = 156;
    private static final double LIST_RIGHT = 1724;
    private static final double LIST_TOP = 590;
    private static final double LIST_BOTTOM = 1218;
    //part of the list that is captured, from the material icon up to the end of the reward text
    private static final double CAPTURE_LEFT = 254;
    private static final double CAPTURE_RIGHT = 900;
    private static final double ICON_COLUMN_WIDTH = 44;
    private static final double TEXT_LEFT = 296;
    private static final double TEXT_HALF_HEIGHT = 17;
    //row edges relative to the center of the material icon
    private static final double ROW_ABOVE_ICON = 62;
    private static final double ROW_BELOW_ICON = 32;
    private static final double ROW_HEIGHT = 98.4;
    private static final double LABEL_RIGHT = 1192;

    @Getter
    private int contentWidth;
    @Getter
    private int contentHeight;
    @Getter
    private double scale = 1;
    private double offsetX;
    private double offsetY;

    public MissionRewardMenu(final int contentWidth, final int contentHeight) {
        update(contentWidth, contentHeight);
    }

    public final void update(final int contentWidth, final int contentHeight) {
        this.contentWidth = contentWidth;
        this.contentHeight = contentHeight;
        this.scale = Math.min(contentWidth / BASE_WIDTH, contentHeight / BASE_HEIGHT);
        this.offsetX = (contentWidth - BASE_WIDTH * this.scale) / 2;
        this.offsetY = (contentHeight - BASE_HEIGHT * this.scale) / 2;
    }

    /**
     * Area to capture, relative to the game window.
     */
    public Rectangle getCapture() {
        return rectangle(CAPTURE_LEFT, LIST_TOP, CAPTURE_RIGHT, LIST_BOTTOM);
    }

    /**
     * Width of the column containing the material icons, starting at the left of the capture.
     */
    public int getIconColumnWidth() {
        return (int) Math.round(ICON_COLUMN_WIDTH * this.scale);
    }

    /**
     * Area of the reward text, relative to the capture.
     *
     * @param iconY center of the material icon, relative to the capture
     */
    public Rectangle getRewardText(final int iconY) {
        return new Rectangle(
                (TEXT_LEFT - CAPTURE_LEFT) * this.scale,
                iconY - TEXT_HALF_HEIGHT * this.scale,
                (CAPTURE_RIGHT - CAPTURE_LEFT) * this.scale,
                iconY + TEXT_HALF_HEIGHT * this.scale);
    }

    /**
     * Visible area of a mission, relative to the game window.
     *
     * @param iconY center of the material icon, relative to the capture
     */
    public Rectangle getRow(final int iconY) {
        final Rectangle list = rectangle(LIST_LEFT, LIST_TOP, LIST_RIGHT, LIST_BOTTOM);
        final double center = getCapture().getY() + iconY;
        return new Rectangle(
                list.getX(),
                Math.max(list.getY(), center - ROW_ABOVE_ICON * this.scale),
                list.getMaxX(),
                Math.min(list.getMaxY(), center + ROW_BELOW_ICON * this.scale));
    }

    /**
     * Area available for the overlay label, relative to the game window. It does not overlap the captured area,
     * because the overlay itself is visible on captures.
     *
     * @param iconY center of the material icon, relative to the capture
     */
    public Rectangle getLabel(final int iconY) {
        final Rectangle capture = getCapture();
        final double center = capture.getY() + iconY;
        return new Rectangle(
                capture.getMaxX() + 4 * this.scale,
                center - TEXT_HALF_HEIGHT * this.scale,
                this.offsetX + LABEL_RIGHT * this.scale,
                center + TEXT_HALF_HEIGHT * this.scale);
    }

    public double getRowHeight() {
        return ROW_HEIGHT * this.scale;
    }

    public double getFontSize() {
        return 24 * this.scale;
    }

    private Rectangle rectangle(final double x, final double y, final double maxX, final double maxY) {
        return new Rectangle(
                this.offsetX + x * this.scale,
                this.offsetY + y * this.scale,
                this.offsetX + maxX * this.scale,
                this.offsetY + maxY * this.scale);
    }
}
