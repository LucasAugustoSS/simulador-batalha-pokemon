package com.github.lucasaugustoss.simulator.actions;

import com.github.lucasaugustoss.data.classes.Move;
import com.github.lucasaugustoss.data.classes.Pokemon;

public class Action {
    public Move move;
    public Pokemon user;
    public ActionTargetList targets;
    public int switchIndex;

    public int priorityBracket;
    public int actionSpeed;

    public Action actionTetheredBefore;
    public Action actionTetheredAfter;
    public boolean lockedAtStartOfBracket;
    public boolean lockedAtEndOfBracket;

    public boolean executed;

    public Action(Move move, Pokemon user, Pokemon target) {
        this.move = move;
        this.user = user;
        this.targets = new ActionTargetList(
            new ActionTarget(target)
        );
    }

    public Action(Move move, Pokemon user, ActionTargetList targets) {
        this.move = move;
        this.user = user;
        this.targets = targets;
    }

    public Action(Move move, Pokemon user, int switchIndex) {
        this.move = move;
        this.user = user;
        this.switchIndex = switchIndex;
    }

    public void tether(Action actionBefore) {
        actionTetheredBefore = actionBefore;

        if (actionBefore.actionTetheredAfter != null &&
            actionBefore.actionTetheredAfter != this) {
            actionBefore.actionTetheredAfter.tether(this);
        }
        actionBefore.actionTetheredAfter = this;

        if (actionBefore.lockedAtStartOfBracket) {
            lockAtStart();
        }
        if (actionBefore.lockedAtEndOfBracket) {
            lockAtEnd();
        }
    }

    public void lockAtStart() {
        lockedAtStartOfBracket = true;
        if (actionTetheredBefore != null) {
            actionTetheredBefore.lockAtStart();
        }
    }

    public void lockAtEnd() {
        lockedAtEndOfBracket = true;
        if (actionTetheredAfter != null) {
            actionTetheredAfter.lockAtEnd();
        }
    }



    // debug

    public void getBeforeSequence() {
        System.out.print(move.getName());

        if (actionTetheredBefore != null) {
            System.out.print(" <-- ");
            actionTetheredBefore.getBeforeSequence();
        } else {
            System.out.println();
        }
    }

    public void getAfterSequence() {
        System.out.print(move.getName());

        if (actionTetheredAfter != null) {
            System.out.print(" --> ");
            actionTetheredAfter.getAfterSequence();
        } else {
            System.out.println();
        }
    }

    public Action lastAfter() {
        if (actionTetheredAfter != null) {
            return actionTetheredAfter.lastAfter();
        }
        return this;
    }
}
