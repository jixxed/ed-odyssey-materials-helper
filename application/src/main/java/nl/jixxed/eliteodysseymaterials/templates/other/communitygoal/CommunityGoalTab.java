/*
 * Copyright (c) 2026 Jixxed
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package nl.jixxed.eliteodysseymaterials.templates.other.communitygoal;

import javafx.scene.control.ScrollPane;
import lombok.extern.slf4j.Slf4j;
import nl.edomh.core.domain.Goal;
import nl.edomh.core.service.LocaleService;
import nl.edomh.core.service.UserPreferencesService;
import nl.edomh.core.service.cg.CommunityGoalsService;
import nl.edomh.core.service.event.AvailableCommunityGoalsEvent;
import nl.edomh.core.service.event.EdomhAuthConnectionEvent;
import nl.edomh.core.service.event.EdomhAuthFailureEvent;
import nl.edomh.core.service.event.EventService;
import nl.edomh.ui.shared.builder.BoxBuilder;
import nl.edomh.ui.shared.builder.ScrollPaneBuilder;
import nl.edomh.ui.shared.enums.OtherTabType;
import nl.edomh.ui.shared.templates.destroyables.DestroyableEventTemplate;
import nl.edomh.ui.shared.templates.destroyables.DestroyableVBox;
import nl.edomh.ui.shared.templates.generic.Auth;
import nl.jixxed.eliteodysseymaterials.service.event.GoalSelectedEvent;
import nl.jixxed.eliteodysseymaterials.templates.other.OtherTab;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Slf4j
public class CommunityGoalTab extends OtherTab implements DestroyableEventTemplate {

    private DestroyableVBox communityGoalsBox;
    private Goal selectedGoal;
    private List<CommunityGoal> communityGoals = new ArrayList<>();

    public CommunityGoalTab() {
        initComponents();
        initEventHandling();
    }

    @Override
    public void initComponents() {
        this.getStyleClass().add("community-goal-tab");
        this.addBinding(this.textProperty(), LocaleService.getStringBinding("tabs.communitygoal"));
        final CommunityGoalMenu menu = new CommunityGoalMenu();
        this.communityGoalsBox = BoxBuilder.builder()
                .withStyleClass("community-goals")
                .buildVBox();
        final DestroyableVBox content = BoxBuilder.builder()
                .withStyleClass("contents")
                .withNodes(menu, this.communityGoalsBox).buildVBox();
        ScrollPane scrollPane = register(ScrollPaneBuilder.builder()
                .withStyleClass("community-goal-tab-content")
                .withContent(content)
                .build());
        this.setContent(scrollPane);
        refreshContent();

    }

    @Override
    public void initEventHandling() {
//        register(EventService.addListener(true, this, CommunityGoalEvent.class, _ -> refreshContent()));
        register(EventService.addListener(true, this, GoalSelectedEvent.class, event -> {
            if (!Objects.equals(selectedGoal, event.getSelected())) {
                selectedGoal = event.getSelected();
                refreshContent();
            }
        }));
        register(EventService.addListener(true, this, AvailableCommunityGoalsEvent.class, event -> {
            if(communityGoals.isEmpty()) {
                refreshContent();
            }
        }));

        register(EventService.addListener(true, this, 9, EdomhAuthFailureEvent.class, _ -> {
            refreshContent();
        }));

        register(EventService.addListener(true, this, 9, EdomhAuthConnectionEvent.class, _ -> {
            refreshContent();
        }));
    }

    private void refreshContent() {
        communityGoals.clear();
        if (UserPreferencesService.getPreference("edomh.auth", "").isEmpty()) {
            this.communityGoalsBox.getNodes().clear();
            this.communityGoalsBox.getNodes().addAll(new Auth());
        } else {
            if ((Goal.ACTIVE.equals(selectedGoal))) {
                List<CommunityGoal> list = new ArrayList<>();
                List<Goal> activeGoals = getActiveGoals();
                for (int i = 0; i < activeGoals.size(); i++) {
                    Goal g = activeGoals.get(i);
                    CommunityGoal communityGoal = new CommunityGoal(g, i + 1);
                    list.add(communityGoal);
                }
                communityGoals.addAll(list);
            } else if (selectedGoal != null) {
                communityGoals.add(new CommunityGoal(selectedGoal, 1));
            }
            this.communityGoalsBox.getNodes().clear();
            this.communityGoalsBox.getNodes().addAll(communityGoals);
        }
    }

    private List<Goal> getActiveGoals() {
        return CommunityGoalsService.getAvailableCommunityGoals().stream().filter(Goal::getActive).toList();
    }

    @Override
    public OtherTabType getTabType() {
        return OtherTabType.COMMUNITYGOAL;
    }
}
