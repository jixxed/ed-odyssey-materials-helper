/*
 * Copyright (c) 2026 Jixxed
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package nl.jixxed.eliteodysseymaterials.templates.horizons.shipbuilder;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Point2D;
import javafx.scene.transform.Scale;
import javafx.util.Duration;
import lombok.extern.slf4j.Slf4j;
import nl.edomh.ui.shared.builder.PaneBuilder;
import nl.edomh.ui.shared.builder.ResizableImageViewBuilder;
import nl.edomh.core.domain.ApplicationState;
import nl.edomh.core.domain.ships.ImageSlot;
import nl.edomh.core.domain.ships.Ship;
import nl.edomh.core.domain.ships.SlotType;
import nl.edomh.ui.shared.templates.destroyables.*;
import org.jspecify.annotations.NonNull;

@Slf4j
public class ShipView extends DestroyableStackPane implements DestroyableTemplate {

    private static final ApplicationState APPLICATION_STATE = ApplicationState.getInstance();
    private final SlotBox slotBox;
    private DestroyableCircle target;
    private DestroyableCircle target2;
    private DestroyableCircle target3;
    private DestroyableResizableImageView shipImage;
    private DestroyableGroup zoomGroup;
    private DestroyablePane viewport;
    private ParallelTransition zoomAndCenter;
    private DestroyablePane container;
    private double scaleFactor;

    public ShipView(SlotBox slotBox) {
        this.slotBox = slotBox;
        initComponents();
    }

    @Override
    public void initComponents() {
        this.getStyleClass().add("ship-view");
        final Ship ship = APPLICATION_STATE.getShip();
        if (ship == null) {
            log.warn("Ship is null, cannot initialize ShipView.");
            return;
        }
        final int imageIndex = getImageIndex();
        shipImage = ResizableImageViewBuilder.builder()
                .withImage("nl/edomh/ui/shared/images/ships/ship/" + ship.getShipType().name().toLowerCase() + "." + imageIndex + ".png")
                .withStyleClass("ship-view-image")
                .withPreserveRatio(true)
                .build();
        target = new DestroyableCircle();
        target2 = new DestroyableCircle();
        target3 = new DestroyableCircle();
        target.getStyleClass().add("target");
        target2.getStyleClass().add("target");
        target3.getStyleClass().add("target");
        zoomGroup = new DestroyableGroup(shipImage, target, target2, target3);
        viewport = PaneBuilder.builder()
                .withStyleClass("viewport")
                .withNodes(zoomGroup)
                .build();
        container = PaneBuilder.builder()
                .withStyleClass("container")
                .build();
        this.getNodes().addAll(viewport, container);
//        if (ship == null) {//can happen directly after selecting a ship in the list
//            return;
//        }
    }

    public void animate() {
        if (slotBox.getSlot() instanceof ImageSlot imageSlot) {
            scaleFactor = imageSlot.getScale();
            final double x = this.shipImage.getWidth() / 1920D * imageSlot.getX();
            final double y = this.shipImage.getHeight() / 1080D * imageSlot.getY();
            this.target.setCenterX(x);
            this.target.setCenterY(y);
            if(imageSlot.getX2() != null && imageSlot.getY2() != null) {
                this.target2.setCenterX(this.shipImage.getWidth() / 1920D * imageSlot.getX2());
                this.target2.setCenterY(this.shipImage.getHeight() / 1080D * imageSlot.getY2());
                this.target2.setVisible(true);
                this.target2.setManaged(true);
            }else{
                this.target2.setVisible(false);
                this.target2.setManaged(false);
            }
            if(imageSlot.getX3() != null && imageSlot.getY3() != null) {
                this.target3.setCenterX(this.shipImage.getWidth() / 1920D * imageSlot.getX3());
                this.target3.setCenterY(this.shipImage.getHeight() / 1080D * imageSlot.getY3());
                this.target3.setVisible(true);
                this.target3.setManaged(true);
            }else{
                this.target3.setVisible(false);
                this.target3.setManaged(false);
            }
            resetZoom();
            Platform.runLater(this::zoomToTarget);
        }
    }

    private int getImageIndex() {
        final Ship ship = APPLICATION_STATE.getShip();
        int index = slotBox.getSlot().getIndex();
        int imageIndex = -1;
        if (slotBox.getSlot().getSlotType() == SlotType.HARDPOINT || slotBox.getSlot().getSlotType() == SlotType.MINING_HARDPOINT) {
            imageIndex = ship.getHardpointSlots().get(Math.min(index, ship.getHardpointSlots().size() - 1)).getImageIndex();
        } else if (slotBox.getSlot().getSlotType() == SlotType.UTILITY) {
            imageIndex = ship.getUtilitySlots().get(Math.min(index, ship.getUtilitySlots().size() - 1)).getImageIndex();
        }
        return imageIndex;
    }

    public void resetZoom() {
        if (zoomAndCenter != null && zoomAndCenter.getStatus() == ParallelTransition.Status.RUNNING) {
            zoomAndCenter.stop();
        }
        // Reset scale
        zoomGroup.setScaleX(1.0);
        zoomGroup.setScaleY(1.0);

        // Reset position
        zoomGroup.setTranslateX(0.0);
        zoomGroup.setTranslateY(0.0);
    }

    public void zoomToTarget() {

        // Get target position in scene coordinates
        Point2D center = getCenter();
        Point2D targetInScene = target.localToScene(center.getX(), center.getY());

        // Get viewport center in scene coordinates
        double viewportCenterX = viewport.getWidth() / 2.0;
        double viewportCenterY = viewport.getHeight() / 2.0;
        Point2D viewportCenterInScene = viewport.localToScene(viewportCenterX, viewportCenterY);

        // Calculate the required movement to center the target
        double deltaX = viewportCenterInScene.getX() - targetInScene.getX();
        double deltaY = viewportCenterInScene.getY() - targetInScene.getY();

        // Clear previous transforms
        zoomGroup.getTransforms().clear();

        // Create a scale transform with the pivot point at the target's position
        Point2D targetInParent = target.localToParent(center.getX(), center.getY());
        Scale scale = new Scale(1, 1, targetInParent.getX(), targetInParent.getY());
        zoomGroup.getTransforms().add(scale);

        // Animate the scale to 2x
        Timeline scaleTimeline = new Timeline(
                new KeyFrame(Duration.millis(3000),
                        new KeyValue(scale.xProperty(), scaleFactor),
                        new KeyValue(scale.yProperty(), scaleFactor)
                )
        );

        // Animate the translation to center the target
        TranslateTransition translateTransition = new TranslateTransition(Duration.millis(3000), zoomGroup);
        translateTransition.setByX(deltaX);
        translateTransition.setByY(deltaY);
        translateTransition.setInterpolator(Interpolator.EASE_BOTH);

        // Run both animations together
        zoomAndCenter = new ParallelTransition(scaleTimeline, translateTransition);
        zoomAndCenter.play();
    }

    private Point2D getCenter() {
        double centerX = target.getCenterX();
        double centerY = target.getCenterY();
        double points = 1;
        if(target2.isVisible()) {
            centerX += target2.getCenterX();
            centerY += target2.getCenterY();
            points++;
        }
        if(target3.isVisible()) {
            centerX += target3.getCenterX();
            centerY += target3.getCenterY();
            points++;
        }
        return new Point2D(centerX/points, centerY/points);
    }
}
