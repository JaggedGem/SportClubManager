package com.sportclub.util;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class AnimationUtil {

    private AnimationUtil() {
    }

    public static void animateViewEntrance(Node node) {
        if (node == null) {
            return;
        }
        node.setOpacity(0);
        node.setTranslateY(14);

        FadeTransition fade = new FadeTransition(Duration.millis(360), node);
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(360), node);
        slide.setFromY(14);
        slide.setToY(0);

        new ParallelTransition(fade, slide).play();
    }

    public static void animateTableRefresh(TableView<?> tableView) {
        if (tableView == null) {
            return;
        }
        FadeTransition fade = new FadeTransition(Duration.millis(220), tableView);
        fade.setFromValue(0.68);
        fade.setToValue(1);
        fade.play();
    }

    public static void animateStyledNodes(Parent root, String styleClass) {
        if (root == null || styleClass == null || styleClass.isBlank()) {
            return;
        }
        Platform.runLater(() -> {
            Set<Node> nodeSet = root.lookupAll("." + styleClass);
            List<Node> nodes = new ArrayList<>(nodeSet);
            nodes.sort(Comparator.comparingDouble(Node::getLayoutY).thenComparingDouble(Node::getLayoutX));

            int index = 0;
            for (Node node : nodes) {
                node.setOpacity(0);
                node.setTranslateY(10);

                FadeTransition fade = new FadeTransition(Duration.millis(280), node);
                fade.setFromValue(0);
                fade.setToValue(1);
                fade.setDelay(Duration.millis(40L * index));

                TranslateTransition slide = new TranslateTransition(Duration.millis(280), node);
                slide.setFromY(10);
                slide.setToY(0);
                slide.setDelay(Duration.millis(40L * index));

                new ParallelTransition(fade, slide).play();
                index++;
            }
        });
    }

    public static void attachHoverMotion(Node node) {
        if (node == null) {
            return;
        }
        EventHandler<? super MouseEvent> existingEnter = node.getOnMouseEntered();
        EventHandler<? super MouseEvent> existingExit = node.getOnMouseExited();

        node.setOnMouseEntered(event -> {
            if (existingEnter != null) {
                existingEnter.handle(event);
            }
            ScaleTransition scale = new ScaleTransition(Duration.millis(120), node);
            scale.setToX(1.02);
            scale.setToY(1.02);
            scale.play();

            TranslateTransition lift = new TranslateTransition(Duration.millis(120), node);
            lift.setToY(-1.5);
            lift.play();
        });

        node.setOnMouseExited(event -> {
            if (existingExit != null) {
                existingExit.handle(event);
            }
            ScaleTransition scale = new ScaleTransition(Duration.millis(120), node);
            scale.setToX(1);
            scale.setToY(1);
            scale.play();

            TranslateTransition drop = new TranslateTransition(Duration.millis(120), node);
            drop.setToY(0);
            drop.play();
        });
    }

    public static void attachHoverToSelector(Parent root, String selector) {
        if (root == null || selector == null || selector.isBlank()) {
            return;
        }
        Platform.runLater(() -> root.lookupAll(selector).forEach(AnimationUtil::attachHoverMotion));
    }
}
