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

import org.assertj.core.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MissionRewardMenuTest {

    @ParameterizedTest
    @CsvSource({"2560,1440", "1920,1080", "3840,2160", "3440,1440", "3840,1600", "1920,1200", "1280,1024"})
    void labelDoesNotCoverCapture(final int width, final int height) {
        final MissionRewardMenu menu = new MissionRewardMenu(width, height);
        final java.awt.Rectangle capture = menu.getCapture().getAwtRectangle().getBounds();
        final java.awt.Rectangle label = menu.getLabel(capture.height / 2).getAwtRectangle().getBounds();

        Assertions.assertThat(label.intersects(capture)).isFalse();
        Assertions.assertThat(new java.awt.Rectangle(width, height).contains(label)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"2560,1440,254,590", "1920,1080,190.5,442.5", "3440,1440,694,590", "1920,1200,190.5,502.5"})
    void centersBoardOnScreen(final int width, final int height, final double x, final double y) {
        final Rectangle capture = new MissionRewardMenu(width, height).getCapture();

        Assertions.assertThat(capture.getX()).isEqualTo(x);
        Assertions.assertThat(capture.getY()).isEqualTo(y);
    }
}
