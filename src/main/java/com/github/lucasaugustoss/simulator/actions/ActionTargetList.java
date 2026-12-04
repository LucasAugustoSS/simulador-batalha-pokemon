package com.github.lucasaugustoss.simulator.actions;

import java.util.ArrayList;
import java.util.List;

import com.github.lucasaugustoss.data.classes.Pokemon;

public class ActionTargetList {
    private List<ActionTarget> targets;

    public ActionTargetList() {
        targets = new ArrayList<>();
    }

    public ActionTargetList(ActionTarget target) {
        targets = new ArrayList<>(List.of(target));
    }

    public ActionTargetList(Pokemon target) {
        this.targets = new ArrayList<>();
        this.targets.add(new ActionTarget(target));
    }

    public ActionTargetList(List<Pokemon> targets) {
        this.targets = new ArrayList<>();

        for (Pokemon target : targets) {
            this.targets.add(new ActionTarget(target));
        }
    }

    public List<ActionTarget> getTargets() {
        return targets;
    }

    public void setTargets(List<ActionTarget> targets) {
        this.targets = targets;
    }

    public void addTarget(ActionTarget target) {
        targets.add(target);
    }

    public void removeTarget(ActionTarget target) {
        targets.remove(target);
    }

    public boolean targetsPosition(Integer[] position) {
        for (ActionTarget target : targets) {
            if (position[0] == target.team && position[1] == target.slot) {
                return true;
            }
        }
        return false;
    }
}
