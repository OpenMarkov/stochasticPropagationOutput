package org.openmarkov.stochasticPropagationOutput.localize;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.annotation_processing.localization_bindings.BindLocalizations;
import org.openmarkov.gui.localize.spi.LocalizeResourcesProvider;

import java.util.Arrays;

@BindLocalizations(filePath = "stochasticpropagationoutput/localize/stochasticPropagationOutput_en.xml", fileIsDirectoryChild = true)
public class StochasticPropagationOutputResourceBundleProvider implements LocalizeResourcesProvider {
    
    @Override
    public @NotNull String getRootOfResources() {
        return "/stochasticpropagationoutput";
    }
}
