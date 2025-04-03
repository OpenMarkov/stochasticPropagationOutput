package org.openmarkov.stochasticPropagationOutput.localize;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.gui.localize.spi.LocalizeResourcesProvider;

import java.util.Arrays;

public class StochasticPropagationOutputResourceBundleProvider implements LocalizeResourcesProvider {
    
    @Override
    public @NotNull String getRootOfResources() {
        return "/stochasticpropagationoutput";
    }
}
