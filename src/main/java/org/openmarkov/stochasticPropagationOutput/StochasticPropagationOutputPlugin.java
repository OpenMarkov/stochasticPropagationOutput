package org.openmarkov.stochasticPropagationOutput;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.localize.LocalizedException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.stochasticPropagationOutput.localize.Nls;

import javax.swing.*;

public class StochasticPropagationOutputPlugin implements ToolPlugin {
    
    @Override public @NotNull String menuOptionText() {
        return Nls.stochasticPropagationOutput.StochasticPropagationOutput.Label.stringify();
    }
    
    @Override public void showDialog(@Nullable JFrame parent) {
        StochasticPropagationOutputFrame frame = new StochasticPropagationOutputFrame(parent);
        LocalizedException error = frame.boundError();
        if (error == null){
            frame.setVisible(true);
        }else{
            error.showException();
        }
    }
}
