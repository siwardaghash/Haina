package model;

import java.util.Random;

/**
 * Common interface for the dice used in HAINA.
 * Each die determines its own range of possible values.
 */
public interface Die {

    int roll(Random random);
}