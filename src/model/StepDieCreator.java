
package model;

/**
 * Concrete Creator for the standard movement die.
 */
public final class StepDieCreator extends DieCreator {

    @Override
    protected Die createDie() {
        return new StepDie();
    }
}
