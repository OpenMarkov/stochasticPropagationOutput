package org.openmarkov.stochasticPropagationOutput.exception;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.BundledOpenMarkovException;
import org.openmarkov.inference.algorithm.likelihoodWeighting.StochasticPropagation;

public class EmptyDatabase extends BundledOpenMarkovException {
    public EmptyDatabase(StochasticPropagation algorithm) {
        this.algorithm = algorithm;
    }
    
    private final StochasticPropagation algorithm;
}
